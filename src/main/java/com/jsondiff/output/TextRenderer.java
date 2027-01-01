package com.jsondiff.output;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jsondiff.core.DiffOp;

import java.io.PrintStream;
import java.util.List;

/**
 * Renders a list of {@link DiffOp}s as human-readable text.
 */
public final class TextRenderer {

    private final ObjectMapper mapper;
    private final boolean color;

    public TextRenderer(ObjectMapper mapper, boolean color) {
        this.mapper = mapper;
        this.color = color;
    }

    public void render(List<DiffOp> ops) {
        render(ops, System.out);
    }

    public void render(List<DiffOp> ops, PrintStream out) {
        if (ops == null) {
            return;
        }
        for (DiffOp op : ops) {
            String p = op.path.isEmpty() ? "/" : op.path;
            String line;
            switch (op.type) {
                case ADD:
                    line = "+ " + p + ": " + node(op.newValue);
                    break;
                case REMOVE:
                    line = "- " + p + ": " + node(op.oldValue);
                    break;
                default:
                    line = "~ " + p + ": " + node(op.oldValue) + " -> " + node(op.newValue);
                    break;
            }
            if (color) {
                line = colorize(op.type, line);
            }
            out.println(line);
        }
    }

    private String node(JsonNode n) {
        if (n == null) {
            return "null";
        }
        try {
            return mapper.writeValueAsString(n);
        } catch (Exception e) {
            return String.valueOf(n);
        }
    }

    private String colorize(DiffOp.Type type, String line) {
        String code;
        if (type == DiffOp.Type.ADD) {
            code = "\u001B[32m";
        } else if (type == DiffOp.Type.REMOVE) {
            code = "\u001B[31m";
        } else {
            code = "\u001B[33m";
        }
        return code + line + "\u001B[0m";
    }
}
