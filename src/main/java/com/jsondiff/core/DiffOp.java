package com.jsondiff.core;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * A single semantic difference between two JSON documents.
 */
public class DiffOp {

    public enum Type { ADD, REMOVE, REPLACE }

    public final Type type;
    public final String path;
    public final JsonNode oldValue;
    public final JsonNode newValue;

    public DiffOp(Type type, String path, JsonNode oldValue, JsonNode newValue) {
        this.type = type;
        this.path = path;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    @Override
    public String toString() {
        return type + " " + path;
    }
}
