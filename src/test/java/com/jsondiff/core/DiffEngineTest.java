package com.jsondiff.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DiffEngineTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void identicalDocumentsProduceNoOps() throws Exception {
        JsonNode a = mapper.readTree("{\"a\":1,\"b\":[1,2]}");
        JsonNode b = mapper.readTree("{\"a\":1,\"b\":[1,2]}");
        assertTrue(new DiffEngine(false).diff(a, b, "").isEmpty());
    }

    @Test
    void replacesScalarValue() throws Exception {
        JsonNode a = mapper.readTree("{\"x\":1}");
        JsonNode b = mapper.readTree("{\"x\":2}");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals(DiffOp.Type.REPLACE, ops.get(0).type);
        assertEquals("/x", ops.get(0).path);
    }

    @Test
    void addsAndRemovesFields() throws Exception {
        JsonNode a = mapper.readTree("{\"a\":1,\"b\":2}");
        JsonNode b = mapper.readTree("{\"a\":1,\"c\":3}");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(2, ops.size());
        assertEquals(DiffOp.Type.REMOVE, ops.get(0).type);
        assertEquals("/b", ops.get(0).path);
        assertEquals(DiffOp.Type.ADD, ops.get(1).type);
        assertEquals("/c", ops.get(1).path);
    }

    @Test
    void replacesArrayElementByIndex() throws Exception {
        JsonNode a = mapper.readTree("[1,2,3]");
        JsonNode b = mapper.readTree("[1,9,3]");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals(DiffOp.Type.REPLACE, ops.get(0).type);
        assertEquals("/1", ops.get(0).path);
    }

    @Test
    void growsArray() throws Exception {
        JsonNode a = mapper.readTree("[1,2]");
        JsonNode b = mapper.readTree("[1,2,3]");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals(DiffOp.Type.ADD, ops.get(0).type);
        assertEquals("/2", ops.get(0).path);
    }

    @Test
    void shrinksArray() throws Exception {
        JsonNode a = mapper.readTree("[1,2,3]");
        JsonNode b = mapper.readTree("[1,2]");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals(DiffOp.Type.REMOVE, ops.get(0).type);
        assertEquals("/2", ops.get(0).path);
    }

    @Test
    void diffsNestedObjects() throws Exception {
        JsonNode a = mapper.readTree("{\"o\":{\"x\":1,\"y\":2}}");
        JsonNode b = mapper.readTree("{\"o\":{\"x\":1,\"y\":3,\"z\":4}}");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(2, ops.size());
    }

    @Test
    void ignoreOrderTreatsArraysAsMultisets() throws Exception {
        JsonNode a = mapper.readTree("{\"v\":[1,2,3]}");
        JsonNode b = mapper.readTree("{\"v\":[3,1,2]}");
        assertTrue(new DiffEngine(true).diff(a, b, "").isEmpty());
        assertFalse(new DiffEngine(false).diff(a, b, "").isEmpty());
    }

    @Test
    void ignoreOrderComparesNestedArraysRecursively() throws Exception {
        JsonNode a = mapper.readTree("[[1,2],[3]]");
        JsonNode b = mapper.readTree("[[3],[2,1]]");
        assertTrue(new DiffEngine(true).diff(a, b, "").isEmpty());
        assertFalse(new DiffEngine(false).diff(a, b, "").isEmpty());
    }

    @Test
    void replacesRootScalar() throws Exception {
        JsonNode a = mapper.readTree("1");
        JsonNode b = mapper.readTree("2");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals(DiffOp.Type.REPLACE, ops.get(0).type);
        assertEquals("", ops.get(0).path);
    }

    @Test
    void escapesPointerSegments() throws Exception {
        JsonNode a = mapper.readTree("{\"a/b\":1}");
        JsonNode b = mapper.readTree("{\"a/b\":2}");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals("/a~1b", ops.get(0).path);
    }

    @Test
    void treatsNumericallyEqualNumbersAsEqual() throws Exception {
        JsonNode a = mapper.readTree("{\"x\":1}");
        JsonNode b = mapper.readTree("{\"x\":1.0}");
        assertTrue(new DiffEngine(false).diff(a, b, "").isEmpty());
    }

    @Test
    void treatsNumericallyEqualNumbersInArrays() throws Exception {
        JsonNode a = mapper.readTree("[1,2]");
        JsonNode b = mapper.readTree("[1.0,2]");
        assertTrue(new DiffEngine(false).diff(a, b, "").isEmpty());
    }

    @Test
    void treatsNumericallyEqualNumbersInUnorderedArrays() throws Exception {
        JsonNode a = mapper.readTree("[1,2]");
        JsonNode b = mapper.readTree("[2.0,1.0]");
        assertTrue(new DiffEngine(true).diff(a, b, "").isEmpty());
        assertFalse(new DiffEngine(false).diff(a, b, "").isEmpty());
    }

    @Test
    void sortsObjectKeysForDeterministicOutput() throws Exception {
        JsonNode a = mapper.readTree("{\"z\":1,\"a\":2}");
        JsonNode b = mapper.readTree("{\"z\":3,\"a\":4}");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "");
        assertEquals(2, ops.size());
        assertEquals("/a", ops.get(0).path);
        assertEquals("/z", ops.get(1).path);
    }

    @Test
    void ignoresTopLevelPath() throws Exception {
        JsonNode a = mapper.readTree("{\"meta\":{\"owner\":\"alice\",\"count\":2},\"version\":1}");
        JsonNode b = mapper.readTree("{\"meta\":{\"owner\":\"bob\",\"count\":3},\"version\":2}");
        List<DiffOp> ops = new DiffEngine(false, List.of("/meta")).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals("/version", ops.get(0).path);
    }

    @Test
    void ignoresNestedPath() throws Exception {
        JsonNode a = mapper.readTree("{\"meta\":{\"owner\":\"alice\",\"count\":2}}");
        JsonNode b = mapper.readTree("{\"meta\":{\"owner\":\"bob\",\"count\":3}}");
        List<DiffOp> ops = new DiffEngine(false, List.of("/meta/owner")).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals("/meta/count", ops.get(0).path);
    }

    @Test
    void ignoresArrayElementPath() throws Exception {
        JsonNode a = mapper.readTree("[1,2,3]");
        JsonNode b = mapper.readTree("[1,9,3]");
        List<DiffOp> ops = new DiffEngine(false, List.of("/1")).diff(a, b, "");
        assertTrue(ops.isEmpty());
    }

    @Test
    void ignoresRemovedObjectField() throws Exception {
        JsonNode a = mapper.readTree("{\"a\":1,\"b\":2}");
        JsonNode b = mapper.readTree("{\"a\":1}");
        List<DiffOp> ops = new DiffEngine(false, List.of("/b")).diff(a, b, "");
        assertTrue(ops.isEmpty());
    }

    @Test
    void ignoresAddedObjectField() throws Exception {
        JsonNode a = mapper.readTree("{\"a\":1}");
        JsonNode b = mapper.readTree("{\"a\":1,\"b\":2}");
        List<DiffOp> ops = new DiffEngine(false, List.of("/b")).diff(a, b, "");
        assertTrue(ops.isEmpty());
    }

    @Test
    void ignoresRemovedArrayElement() throws Exception {
        JsonNode a = mapper.readTree("[1,2]");
        JsonNode b = mapper.readTree("[1]");
        List<DiffOp> ops = new DiffEngine(false, List.of("/1")).diff(a, b, "");
        assertTrue(ops.isEmpty());
    }

    @Test
    void ignoresAddedArrayElement() throws Exception {
        JsonNode a = mapper.readTree("[1]");
        JsonNode b = mapper.readTree("[1,2]");
        List<DiffOp> ops = new DiffEngine(false, List.of("/1")).diff(a, b, "");
        assertTrue(ops.isEmpty());
    }

    @Test
    void ignoresWholeDocumentWhenGivenRootSlash() throws Exception {
        JsonNode a = mapper.readTree("{\"version\":1}");
        JsonNode b = mapper.readTree("{\"version\":2}");
        List<DiffOp> ops = new DiffEngine(false, List.of("/")).diff(a, b, "");
        assertTrue(ops.isEmpty());
    }

    @Test
    void ignoresPathWithTrailingSlash() throws Exception {
        JsonNode a = mapper.readTree("{\"meta\":{\"owner\":\"alice\",\"count\":2}}");
        JsonNode b = mapper.readTree("{\"meta\":{\"owner\":\"bob\",\"count\":3}}");
        List<DiffOp> ops = new DiffEngine(false, List.of("/meta/")).diff(a, b, "");
        assertTrue(ops.isEmpty());
    }

    @Test
    void normalizesBasePathWhitespaceAndTrailingSlashes() throws Exception {
        JsonNode a = mapper.readTree("{\"x\":1}");
        JsonNode b = mapper.readTree("{\"x\":2}");
        List<DiffOp> ops = new DiffEngine(false).diff(a, b, "  /root//  ");
        assertEquals(1, ops.size());
        assertEquals("/root/x", ops.get(0).path);
    }

    @Test
    void normalizesIgnoredPathWhitespaceAndTrailingSlashes() throws Exception {
        JsonNode a = mapper.readTree("{\"meta\":{\"owner\":\"alice\",\"count\":2},\"version\":1}");
        JsonNode b = mapper.readTree("{\"meta\":{\"owner\":\"bob\",\"count\":3},\"version\":2}");
        List<DiffOp> ops = new DiffEngine(false, List.of("  /meta//  ")).diff(a, b, "");
        assertEquals(1, ops.size());
        assertEquals("/version", ops.get(0).path);
    }
}
