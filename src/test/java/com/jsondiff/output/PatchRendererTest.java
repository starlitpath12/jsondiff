package com.jsondiff.output;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jsondiff.core.DiffEngine;
import com.jsondiff.core.DiffOp;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PatchRendererTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void ordersShrinkingArrayRemovalsDescending() throws Exception {
        JsonNode left = mapper.readTree("[0,1,2,3,4]");
        JsonNode right = mapper.readTree("[0,4]");
        List<DiffOp> ops = new DiffEngine(false).diff(left, right, "");

        JsonNode patch = renderPatch(ops, false);
        assertEquals(4, patch.size());
        assertEquals("replace", patch.get(0).get("op").asText());
        assertEquals("/1", patch.get(0).get("path").asText());
        assertEquals("remove", patch.get(1).get("op").asText());
        assertEquals("/4", patch.get(1).get("path").asText());
        assertEquals("remove", patch.get(2).get("op").asText());
        assertEquals("/3", patch.get(2).get("path").asText());
        assertEquals("remove", patch.get(3).get("op").asText());
        assertEquals("/2", patch.get(3).get("path").asText());
    }

    @Test
    void keepsGrowingArrayAdditionsAscending() throws Exception {
        JsonNode left = mapper.readTree("[0,4]");
        JsonNode right = mapper.readTree("[0,1,2,3,4]");
        List<DiffOp> ops = new DiffEngine(false).diff(left, right, "");

        JsonNode patch = renderPatch(ops, true);
        assertEquals(4, patch.size());
        assertEquals("replace", patch.get(0).get("op").asText());
        assertEquals("/1", patch.get(0).get("path").asText());
        assertEquals("add", patch.get(1).get("op").asText());
        assertEquals("/2", patch.get(1).get("path").asText());
        assertEquals("add", patch.get(2).get("op").asText());
        assertEquals("/3", patch.get(2).get("path").asText());
        assertEquals("add", patch.get(3).get("op").asText());
        assertEquals("/4", patch.get(3).get("path").asText());
    }

    @Test
    void keepsOperationsForDifferentArrayParentsInOriginalOrder() throws Exception {
        JsonNode left = mapper.readTree("{\"a\":[0,1,2,3,4],\"b\":[0,1,2,3,4]}");
        JsonNode right = mapper.readTree("{\"a\":[0,4],\"b\":[0,4]}");
        List<DiffOp> ops = new DiffEngine(false).diff(left, right, "");

        JsonNode patch = renderPatch(ops, false);
        assertEquals(8, patch.size());
        assertEquals("/a/1", patch.get(0).get("path").asText());
        assertEquals("/a/4", patch.get(1).get("path").asText());
        assertEquals("/a/3", patch.get(2).get("path").asText());
        assertEquals("/a/2", patch.get(3).get("path").asText());
        assertEquals("/b/1", patch.get(4).get("path").asText());
        assertEquals("/b/4", patch.get(5).get("path").asText());
        assertEquals("/b/3", patch.get(6).get("path").asText());
        assertEquals("/b/2", patch.get(7).get("path").asText());
    }

    private JsonNode renderPatch(List<DiffOp> ops, boolean compact) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
        try {
            new PatchRenderer(mapper, compact).render(ops);
        } finally {
            System.setOut(previous);
        }
        return mapper.readTree(output.toString(StandardCharsets.UTF_8));
    }
}
