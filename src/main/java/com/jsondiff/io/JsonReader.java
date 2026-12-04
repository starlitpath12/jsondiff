package com.jsondiff.io;

import com.fasterxml.jackson.core.JsonParser;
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
        if (spec == null) {
            throw new IllegalArgumentException("input spec must not be null");
        }
        if ("-".equals(spec)) {
            JsonParser parser = MAPPER.createParser(System.in);
            parser.disable(JsonParser.Feature.AUTO_CLOSE_SOURCE);
            return MAPPER.readTree(parser);
        }
        return MAPPER.readTree(new File(spec));
    }

    public static ObjectMapper mapper() {
        return MAPPER;
    }
}
