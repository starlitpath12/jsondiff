package com.jsondiff.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.NullNode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Recursively compares two JSON documents and produces semantic diff operations.
 */
public class DiffEngine {

    private final boolean ignoreOrder;
    private final Set<String> ignoredPaths;

    public DiffEngine(boolean ignoreOrder) {
        this(ignoreOrder, (Collection<String>) null);
    }

    public DiffEngine(boolean ignoreOrder, Collection<String> ignoredPaths) {
        this.ignoreOrder = ignoreOrder;
        this.ignoredPaths = normalizeIgnoredPaths(ignoredPaths);
    }

    public List<DiffOp> diff(JsonNode left, JsonNode right) {
        return diff(left, right, "");
    }

    public List<DiffOp> diff(JsonNode left, JsonNode right, String path) {
        String currentPath = normalizePath(path);
        if (isIgnored(currentPath)) {
            return new ArrayList<>();
        }

        List<DiffOp> ops = new ArrayList<>();
        diffNodes(normalize(left), normalize(right), currentPath, ops);
        return ops;
    }

    private void diffNodes(JsonNode left, JsonNode right, String path, List<DiffOp> ops) {
        if (nodesEqual(left, right)) {
            return;
        }

        if (left.isObject() && right.isObject()) {
            Set<String> keys = new TreeSet<>();
            left.fieldNames().forEachRemaining(keys::add);
            right.fieldNames().forEachRemaining(keys::add);

            for (String key : keys) {
                String childPath = path + "/" + escape(key);
                boolean inLeft = left.has(key);
                boolean inRight = right.has(key);

                if (inLeft && !inRight) {
                    if (!isIgnored(childPath)) {
                        ops.add(new DiffOp(DiffOp.Type.REMOVE, childPath, left.get(key), null));
                    }
                } else if (!inLeft && inRight) {
                    if (!isIgnored(childPath)) {
                        ops.add(new DiffOp(DiffOp.Type.ADD, childPath, null, right.get(key)));
                    }
                } else {
                    ops.addAll(diff(left.get(key), right.get(key), childPath));
                }
            }
        } else if (left.isArray() && right.isArray()) {
            if (ignoreOrder) {
                if (!arraysEqualUnordered(left, right)) {
                    ops.add(new DiffOp(DiffOp.Type.REPLACE, path, left, right));
                }
            } else {
                int limit = Math.max(left.size(), right.size());
                for (int i = 0; i < limit; i++) {
                    String childPath = path + "/" + i;
                    if (i >= left.size()) {
                        if (!isIgnored(childPath)) {
                            ops.add(new DiffOp(DiffOp.Type.ADD, childPath, null, right.get(i)));
                        }
                    } else if (i >= right.size()) {
                        if (!isIgnored(childPath)) {
                            ops.add(new DiffOp(DiffOp.Type.REMOVE, childPath, left.get(i), null));
                        }
                    } else {
                        ops.addAll(diff(left.get(i), right.get(i), childPath));
                    }
                }
            }
        } else {
            ops.add(new DiffOp(DiffOp.Type.REPLACE, path, left, right));
        }
    }

    private boolean nodesEqual(JsonNode left, JsonNode right) {
        if (left == right) {
            return true;
        }
        if (left == null || right == null) {
            left = normalize(left);
            right = normalize(right);
        }
        if (left.getNodeType() != right.getNodeType()) {
            return left.isNumber() && right.isNumber() && numbersEqual(left, right);
        }
        if (left.isNumber() && right.isNumber()) {
            return numbersEqual(left, right);
        }
        if (left.isArray() && right.isArray()) {
            return ignoreOrder ? arraysEqualUnordered(left, right) : arraysEqualOrdered(left, right);
        }
        if (left.isObject() && right.isObject()) {
            if (left.size() != right.size()) {
                return false;
            }
            var fields = left.fieldNames();
            while (fields.hasNext()) {
                String key = fields.next();
                if (!right.has(key) || !nodesEqual(left.get(key), right.get(key))) {
                    return false;
                }
            }
            return true;
        }
        return left.equals(right);
    }

    private boolean arraysEqualOrdered(JsonNode left, JsonNode right) {
        if (left.size() != right.size()) {
            return false;
        }
        for (int i = 0; i < left.size(); i++) {
            if (!nodesEqual(left.get(i), right.get(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean arraysEqualUnordered(JsonNode left, JsonNode right) {
        if (left.size() != right.size()) {
            return false;
        }
        List<JsonNode> remaining = new ArrayList<>();
        for (JsonNode node : right) {
            remaining.add(node);
        }
        for (JsonNode node : left) {
            int match = -1;
            for (int i = 0; i < remaining.size(); i++) {
                if (nodesEqual(node, remaining.get(i))) {
                    match = i;
                    break;
                }
            }
            if (match < 0) {
                return false;
            }
            remaining.remove(match);
        }
        return remaining.isEmpty();
    }

    private boolean numbersEqual(JsonNode left, JsonNode right) {
        return left.decimalValue().compareTo(right.decimalValue()) == 0;
    }

    private JsonNode normalize(JsonNode node) {
        return node == null ? NullNode.getInstance() : node;
    }

    private boolean isIgnored(String path) {
        for (String ignored : ignoredPaths) {
            if (ignored.isEmpty()) {
                return true;
            }
            if (path.equals(ignored) || path.startsWith(ignored + "/")) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> normalizeIgnoredPaths(Collection<String> paths) {
        Set<String> normalized = new LinkedHashSet<>();
        if (paths == null) {
            return normalized;
        }
        for (String raw : paths) {
            if (raw == null) {
                continue;
            }
            String path = raw.trim();
            if (path.startsWith("\uFEFF")) {
                path = path.substring(1).trim();
            }
            if (path.isEmpty() || path.equals("/")) {
                normalized.add("");
                continue;
            }
            while (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            if (!path.startsWith("/")) {
                path = "/" + path;
            }
            normalized.add(path);
        }
        return normalized;
    }

    private static String normalizePath(String path) {
        if (path == null) {
            return "";
        }
        String normalized = path.trim();
        if (normalized.equals("/")) {
            normalized = "";
        }
        while (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (!normalized.isEmpty() && !normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        return normalized;
    }

    private static String escape(String segment) {
        return segment.replace("~", "~0").replace("/", "~1");
    }
}
