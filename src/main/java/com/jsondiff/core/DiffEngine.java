package com.jsondiff.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Recursively compares two JSON nodes and produces a list of {@link DiffOp}s.
 */
public class DiffEngine {

    private final boolean ignoreOrder;

    public DiffEngine(boolean ignoreOrder) {
        this.ignoreOrder = ignoreOrder;
    }

    public List<DiffOp> diff(JsonNode left, JsonNode right, String path) {
        List<DiffOp> ops = new ArrayList<>();
        if (left == null) {
            left = com.fasterxml.jackson.databind.node.NullNode.getInstance();
        }
        if (right == null) {
            right = com.fasterxml.jackson.databind.node.NullNode.getInstance();
        }
        if (left.equals(right)) {
            return ops;
        }

        boolean leftObject = left.isObject();
        boolean rightObject = right.isObject();
        boolean leftArray = left.isArray();
        boolean rightArray = right.isArray();

        if (leftObject && rightObject) {
            ObjectNode lo = (ObjectNode) left;
            ObjectNode ro = (ObjectNode) right;
            Set<String> keys = new TreeSet<>();
            lo.fieldNames().forEachRemaining(keys::add);
            ro.fieldNames().forEachRemaining(keys::add);
            for (String key : keys) {
                String child = path + "/" + escape(key);
                boolean inLeft = lo.has(key);
                boolean inRight = ro.has(key);
                if (!inLeft) {
                    ops.add(new DiffOp(DiffOp.Type.ADD, child, null, ro.get(key)));
                } else if (!inRight) {
                    ops.add(new DiffOp(DiffOp.Type.REMOVE, child, lo.get(key), null));
                } else {
                    ops.addAll(diff(lo.get(key), ro.get(key), child));
                }
            }
        } else if (leftArray && rightArray) {
            if (ignoreOrder) {
                if (!multisetEqual((ArrayNode) left, (ArrayNode) right)) {
                    ops.add(new DiffOp(DiffOp.Type.REPLACE, path, left, right));
                }
            } else {
                ArrayNode la = (ArrayNode) left;
                ArrayNode ra = (ArrayNode) right;
                int n = Math.max(la.size(), ra.size());
                for (int i = 0; i < n; i++) {
                    String child = path + "/" + i;
                    if (i >= la.size()) {
                        ops.add(new DiffOp(DiffOp.Type.ADD, child, null, ra.get(i)));
                    } else if (i >= ra.size()) {
                        ops.add(new DiffOp(DiffOp.Type.REMOVE, child, la.get(i), null));
                    } else {
                        ops.addAll(diff(la.get(i), ra.get(i), child));
                    }
                }
            }
        } else {
            ops.add(new DiffOp(DiffOp.Type.REPLACE, path, left, right));
        }
        return ops;
    }

    private boolean multisetEqual(ArrayNode a, ArrayNode b) {
        if (a.size() != b.size()) {
            return false;
        }
        List<String> left = new ArrayList<>();
        List<String> right = new ArrayList<>();
        for (JsonNode n : a) {
            left.add(n.toString());
        }
        for (JsonNode n : b) {
            right.add(n.toString());
        }
        Collections.sort(left);
        Collections.sort(right);
        return left.equals(right);
    }

    private String escape(String segment) {
        return segment.replace("~", "~0").replace("/", "~1");
    }
}
