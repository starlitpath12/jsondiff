package com.jsondiff.output;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jsondiff.core.DiffOp;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders a list of {@link DiffOp}s as an RFC 6902 JSON Patch array.
 */
public final class PatchRenderer {

    private final ObjectMapper mapper;
    private final boolean compact;
    private final int indent;

    public PatchRenderer(ObjectMapper mapper) {
        this(mapper, false, 2);
    }

    public PatchRenderer(ObjectMapper mapper, boolean compact) {
        this(mapper, compact, 2);
    }

    public PatchRenderer(ObjectMapper mapper, boolean compact, int indent) {
        this.mapper = mapper;
        this.compact = compact;
        this.indent = indent < 0 ? 2 : indent;
    }

    public void render(List<DiffOp> ops) throws Exception {
        render(ops, System.out);
    }

    public void render(List<DiffOp> ops, PrintStream out) throws Exception {
        if (ops == null) {
            ops = List.of();
        }
        // RFC 6902 operations are applied in the order given. Operations on
        // different array elements can invalidate one another if removals are
        // emitted in ascending index order, so direct array-element operations
        // sharing one array parent are ordered with replacements first,
        // removals descending, and additions ascending. Operations for other
        // parents, or operations that are not direct array elements, keep their
        // original relative order.
        List<DiffOp> ordered = orderOps(ops);

        ArrayNode array = mapper.createArrayNode();
        for (DiffOp op : ordered) {
            ObjectNode entry = mapper.createObjectNode();
            switch (op.type) {
                case ADD:
                    entry.put("op", "add");
                    break;
                case REMOVE:
                    entry.put("op", "remove");
                    break;
                default:
                    entry.put("op", "replace");
                    break;
            }
            entry.put("path", op.path);
            if (op.type != DiffOp.Type.REMOVE) {
                JsonNode value = op.newValue;
                if (value == null) {
                    value = NullNode.getInstance();
                }
                entry.set("value", value);
            }
            array.add(entry);
        }
        if (compact || indent <= 0) {
            out.println(mapper.writeValueAsString(array));
        } else if (indent == 2) {
            out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(array));
        } else {
            DefaultPrettyPrinter prettyPrinter = new DefaultPrettyPrinter();
            DefaultIndenter indenter = new DefaultIndenter(" ".repeat(indent), "\n");
            prettyPrinter.indentObjectsWith(indenter);
            prettyPrinter.indentArraysWith(indenter);
            out.println(mapper.writer(prettyPrinter).writeValueAsString(array));
        }
    }

    private static List<DiffOp> orderOps(List<DiffOp> ops) {
        // Reorder only contiguous runs of direct siblings of the same array
        // parent. This keeps the comparator transitive and avoids moving an
        // operation past an operation from a different array parent.
        List<DiffOp> ordered = new ArrayList<>(ops);
        int i = 0;
        while (i < ordered.size()) {
            ArrayContext current = arrayContext(ordered.get(i).path);
            if (current == null) {
                i++;
                continue;
            }

            int j = i + 1;
            while (j < ordered.size()) {
                ArrayContext next = arrayContext(ordered.get(j).path);
                if (next == null || !next.parent.equals(current.parent)) {
                    break;
                }
                j++;
            }

            if (j - i > 1) {
                List<DiffOp> run = new ArrayList<>(ordered.subList(i, j));
                run.sort((left, right) -> {
                    int byType = Integer.compare(typeRank(left.type), typeRank(right.type));
                    if (byType != 0) {
                        return byType;
                    }
                    ArrayContext leftContext = arrayContext(left.path);
                    ArrayContext rightContext = arrayContext(right.path);
                    if (left.type == DiffOp.Type.REMOVE) {
                        return Integer.compare(rightContext.index, leftContext.index);
                    }
                    return Integer.compare(leftContext.index, rightContext.index);
                });
                for (int k = 0; k < run.size(); k++) {
                    ordered.set(i + k, run.get(k));
                }
            }

            i = j;
        }
        return ordered;
    }

    private static int typeRank(DiffOp.Type type) {
        switch (type) {
            case REPLACE:
                return 0;
            case REMOVE:
                return 1;
            case ADD:
                return 2;
            default:
                return 3;
        }
    }

    private static ArrayContext arrayContext(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        int slash = path.lastIndexOf('/');
        if (slash < 0) {
            return null;
        }
        String parent = path.substring(0, slash);
        String segment = path.substring(slash + 1);
        if (segment.isEmpty()) {
            return null;
        }
        if (segment.length() > 1 && segment.charAt(0) == '0') {
            return null;
        }
        for (int i = 0; i < segment.length(); i++) {
            if (!Character.isDigit(segment.charAt(i))) {
                return null;
            }
        }
        try {
            return new ArrayContext(parent, Integer.parseInt(segment));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private record ArrayContext(String parent, int index) {
    }
}
