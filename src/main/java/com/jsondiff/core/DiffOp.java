package com.jsondiff.core;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Objects;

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
        this.path = path == null ? "" : path;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DiffOp)) {
            return false;
        }
        DiffOp other = (DiffOp) o;
        return type == other.type
                && Objects.equals(path, other.path)
                && Objects.equals(oldValue, other.oldValue)
                && Objects.equals(newValue, other.newValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, path, oldValue, newValue);
    }

    @Override
    public String toString() {
        return type + " " + path;
    }
}
