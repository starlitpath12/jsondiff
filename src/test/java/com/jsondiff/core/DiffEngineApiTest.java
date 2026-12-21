package com.jsondiff.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiffEngineApiTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void diffWithoutBasePathWorks() throws Exception {
        JsonNode left = mapper.readTree("{\"x\":1}");
        JsonNode right = mapper.readTree("{\"x\":2}");
        List<DiffOp> ops = new DiffEngine(false).diff(left, right);
        assertEquals(1, ops.size());
        assertEquals(DiffOp.Type.REPLACE, ops.get(0).type);
        assertEquals("/x", ops.get(0).path);
    }
}
