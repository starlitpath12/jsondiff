package com.jsondiff.io;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Reads JSON from a file path or from standard input when the spec is "-".
 */
public final class JsonReader {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonReader() {
    }

    public static JsonNode read(String spec) throws IOException {
        if (spec == null) {
            throw new IllegalArgumentException("input spec must not be null");
        }
        byte[] bytes;
        if ("-".equals(spec)) {
            bytes = System.in.readAllBytes();
        } else {
            bytes = Files.readAllBytes(Paths.get(spec));
        }

        int offset = 0;
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xEF
                && (bytes[1] & 0xFF) == 0xBB
                && (bytes[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        return MAPPER.readTree(new ByteArrayInputStream(bytes, offset, bytes.length - offset));
    }

    public static ObjectMapper mapper() {
        return MAPPER;
    }
}
