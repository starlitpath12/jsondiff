package com.jsondiff.output;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jsondiff.core.DiffOp;

import java.util.List;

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
        ArrayNode array = mapper.createArrayNode();
        for (DiffOp op : ops) {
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
}
