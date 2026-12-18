package com.jsondiff.output;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jsondiff.core.DiffOp;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Renders a list of {@link DiffOp}s as an RFC 6902 JSON Patch array.
 */
public final class PatchRenderer {

    private final ObjectMapper mapper;
    private final boolean compact;

    public PatchRenderer(ObjectMapper mapper) {
        this(mapper, false);
    }

    public PatchRenderer(ObjectMapper mapper, boolean compact) {
        this.mapper = mapper;
        this.compact = compact;
    }

    public void render(List<DiffOp> ops) throws Exception {
        // RFC 6902 operations are applied in the order given. Operations on
        // different array elements can invalidate one another if removals are
        // emitted in ascending index order, so order direct array-element
        // operations with replacements first, removals descending, and
        // additions ascending. Operations that do not share an array parent
        // keep their original relative order.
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
        if (compact) {
            System.out.println(mapper.writeValueAsString(array));
        } else {
            System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(array));
        }
    }

    private static List<DiffOp> orderOps(List<DiffOp> ops) {
        List<DiffOp> ordered = new ArrayList<>(ops.size());
        Set<String> emittedParents = new LinkedHashSet<>();

        for (int i = 0; i < ops.size(); i++) {
            ArrayContext context = arrayContext(ops.get(i).path);
            if (context == null) {
                ordered.add(ops.get(i));
                continue;
            }
            if (emittedParents.contains(context.parent)) {
                continue;
            }

            List<DiffOp> group = new ArrayList<>();
            for (DiffOp candidate : ops) {
                ArrayContext candidateContext = arrayContext(candidate.path);
                if (candidateContext != null
                        && candidateContext.parent.equals(context.parent)) {
                    group.add(candidate);
                }
            }
            group.sort(PatchRenderer::compareArrayOps);
            ordered.addAll(group);
            emittedParents.add(context.parent);
        }

        return ordered;
    }

    private static int compareArrayOps(DiffOp left, DiffOp right) {
        ArrayContext leftContext = arrayContext(left.path);
        ArrayContext rightContext = arrayContext(right.path);
        if (leftContext == null || rightContext == null
                || !leftContext.parent.equals(rightContext.parent)) {
            return 0;
        }

        int byType = Integer.compare(typeRank(left.type), typeRank(right.type));
        if (byType != 0) {
            return byType;
        }
        if (left.type == DiffOp.Type.REMOVE) {
            return Integer.compare(rightContext.index, leftContext.index);
        }
        return Integer.compare(leftContext.index, rightContext.index);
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
