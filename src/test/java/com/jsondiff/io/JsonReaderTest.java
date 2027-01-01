package com.jsondiff.io;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonReaderTest {

    @Test
    void readsUtf8BomFile() throws Exception {
        Path file = Files.createTempFile("jsondiff-jsonreader", ".json");
        Files.write(file, "\uFEFF{\"x\":1}".getBytes(StandardCharsets.UTF_8));
        JsonNode node = JsonReader.read(file.toString());
        assertEquals(1, node.get("x").asInt());
    }
}
