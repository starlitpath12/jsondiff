package com.jsondiff.io;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;

/**
 * Reads JSON from a file path or from standard input when the spec is "-".
 */
public final class JsonReader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonReader() {
    }

    public static JsonNode read(String spec) throws IOException {
        if ("-".equals(spec)) {
            return MAPPER.readTree(System.in);
        }
        return MAPPER.readTree(new File(spec));
    }

    public static ObjectMapper mapper() {
        return MAPPER;
    }
}
