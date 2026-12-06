package com.jsondiff.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Recursively compares two JSON nodes and produces a list of {@link DiffOp}s.
 */
public class DiffEngine {

    private final boolean ignoreOrder;

    public DiffEngine(boolean ignoreOrder) {
        this.ignoreOrder = ignoreOrder;
    }

    public List<DiffOp> diff(JsonNode left, JsonNode right, String path) {
        if (path == null) {
            path = "";
        }
        List<DiffOp> ops = new ArrayList<>();
        if (left == null) {
            left = com.fasterxml.jackson.databind.node.NullNode.getInstance();
        }
        if (right == null) {
            right = com.fasterxml.jackson.databind.node.NullNode.getInstance();
        }
        if (sameNode(left, right)) {
            return ops;
        }

        boolean leftObject = left.isObject();
        boolean rightObject = right.isObject();
        boolean leftArray = left.isArray();
        boolean rightArray = right.isArray();

        if (leftObject && rightObject) {
            ObjectNode lo = (ObjectNode) left;
            ObjectNode ro = (ObjectNode) right;
            Set<String> keys = new LinkedHashSet<>();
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
                int common = Math.min(la.size(), ra.size());
                for (int i = 0; i < common; i++) {
                    String child = path + "/" + i;
                    ops.addAll(diff(la.get(i), ra.get(i), child));
                }
                if (la.size() > ra.size()) {
                    for (int i = la.size() - 1; i >= ra.size(); i--) {
                        ops.add(new DiffOp(DiffOp.Type.REMOVE, path + "/" + i, la.get(i), null));
                    }
                } else if (la.size() < ra.size()) {
                    for (int i = la.size(); i < ra.size(); i++) {
                        ops.add(new DiffOp(DiffOp.Type.ADD, path + "/" + i, null, ra.get(i)));
                    }
                }
            }
        } else {
            ops.add(new DiffOp(DiffOp.Type.REPLACE, path, left, right));
        }
        return ops;
    }

    private boolean sameNode(JsonNode a, JsonNode b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (a.isNumber() && b.isNumber()) {
            return a.decimalValue().compareTo(b.decimalValue()) == 0;
        }
        if (a.isArray() && b.isArray()) {
            ArrayNode aa = (ArrayNode) a;
            ArrayNode bb = (ArrayNode) b;
            if (aa.size() != bb.size()) {
                return false;
            }
            for (int i = 0; i < aa.size(); i++) {
                if (!sameNode(aa.get(i), bb.get(i))) {
                    return false;
                }
            }
            return true;
        }
        if (a.isObject() && b.isObject()) {
            ObjectNode oa = (ObjectNode) a;
            ObjectNode ob = (ObjectNode) b;
            if (oa.size() != ob.size()) {
                return false;
            }
            for (String key : iterableFieldNames(oa)) {
                if (!ob.has(key) || !sameNode(oa.get(key), ob.get(key))) {
                    return false;
                }
            }
            return true;
        }
        return a.equals(b);
    }

    private Iterable<String> iterableFieldNames(ObjectNode node) {
        List<String> keys = new ArrayList<>();
        node.fieldNames().forEachRemaining(keys::add);
        return keys;
    }

    private boolean multisetEqual(ArrayNode a, ArrayNode b) {
        if (a.size() != b.size()) {
            return false;
        }
        List<JsonNode> remaining = new ArrayList<>();
        for (JsonNode node : b) {
            remaining.add(node);
        }
        for (JsonNode node : a) {
            int match = -1;
            for (int i = 0; i < remaining.size(); i++) {
                if (nodesEqualIgnoringOrder(node, remaining.get(i))) {
                    match = i;
                    break;
                }
            }
            if (match < 0) {
                return false;
            }
            remaining.remove(match);
        }
        return true;
    }

    private boolean nodesEqualIgnoringOrder(JsonNode a, JsonNode b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (a.isNumber() && b.isNumber()) {
            return a.decimalValue().compareTo(b.decimalValue()) == 0;
        }
        if (a.isArray() && b.isArray()) {
            return multisetEqual((ArrayNode) a, (ArrayNode) b);
        }
        if (a.isObject() && b.isObject()) {
            ObjectNode oa = (ObjectNode) a;
            ObjectNode ob = (ObjectNode) b;
            if (oa.size() != ob.size()) {
                return false;
            }
            List<String> keys = new ArrayList<>();
            oa.fieldNames().forEachRemaining(keys::add);
            ob.fieldNames().forEachRemaining(keys::add);
            LinkedHashSet<String> uniqueKeys = new LinkedHashSet<>(keys);
            for (String key : uniqueKeys) {
                if (!oa.has(key) || !ob.has(key)) {
                    return false;
                }
                if (!nodesEqualIgnoringOrder(oa.get(key), ob.get(key))) {
                    return false;
                }
            }
            return true;
        }
        return a.equals(b);
    }

    private String escape(String segment) {
        return segment.replace("~", "~0").replace("/", "~1");
    }
}
