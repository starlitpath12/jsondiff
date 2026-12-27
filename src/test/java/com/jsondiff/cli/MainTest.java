package com.jsondiff.cli;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    @Test
    void versionOptionPrintsVersionAndExitsZero() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
        try {
            assertEquals(0, Main.run(new String[]{"--version"}));
        } finally {
            System.setOut(previous);
        }
        assertTrue(output.toString(StandardCharsets.UTF_8).contains("jsondiff " + Main.VERSION));
    }

    @Test
    void writesResultToOutputFile() throws Exception {
        Path directory = Files.createTempDirectory("jsondiff-main-test");
        Path left = directory.resolve("left.json");
        Path right = directory.resolve("right.json");
        Path output = directory.resolve("diff.txt");
        Files.writeString(left, "{\"x\":1}", StandardCharsets.UTF_8);
        Files.writeString(right, "{\"x\":2}", StandardCharsets.UTF_8);

        assertEquals(1, Main.run(new String[]{"--output", output.toString(), left.toString(), right.toString()}));
        assertEquals("~ /x: 1 -> 2\n", Files.readString(output, StandardCharsets.UTF_8));
    }

    @Test
    void basePathOptionPrefixesPaths() throws Exception {
        Path directory = Files.createTempDirectory("jsondiff-main-test");
        Path left = directory.resolve("left.json");
        Path right = directory.resolve("right.json");
        Files.writeString(left, "{\"x\":1}", StandardCharsets.UTF_8);
        Files.writeString(right, "{\"x\":2}", StandardCharsets.UTF_8);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
        try {
            assertEquals(1, Main.run(new String[]{"--base-path", "/root/", left.toString(), right.toString()}));
        } finally {
            System.setOut(previous);
        }
        assertEquals("~ /root/x: 1 -> 2\n", output.toString(StandardCharsets.UTF_8));
    }

    @Test
    void basePathAliasPrefixFormWorks() throws Exception {
        Path directory = Files.createTempDirectory("jsondiff-main-test");
        Path left = directory.resolve("left.json");
        Path right = directory.resolve("right.json");
        Files.writeString(left, "{\"x\":1}", StandardCharsets.UTF_8);
        Files.writeString(right, "{\"x\":2}", StandardCharsets.UTF_8);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
        try {
            assertEquals(1, Main.run(new String[]{"--prefix=/embedded", left.toString(), right.toString()}));
        } finally {
            System.setOut(previous);
        }
        assertEquals("~ /embedded/x: 1 -> 2\n", output.toString(StandardCharsets.UTF_8));
    }

    @Test
    void summaryOptionPrintsDifferenceCounts() throws Exception {
        Path directory = Files.createTempDirectory("jsondiff-main-test");
        Path left = directory.resolve("left.json");
        Path right = directory.resolve("right.json");
        Files.writeString(left, "{\"a\":1,\"b\":2,\"c\":3}", StandardCharsets.UTF_8);
        Files.writeString(right, "{\"a\":9,\"d\":4}", StandardCharsets.UTF_8);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
        try {
            assertEquals(1, Main.run(new String[]{"--summary", left.toString(), right.toString()}));
        } finally {
            System.setOut(previous);
        }
        assertEquals("3 differences (1 added, 1 removed, 1 changed)\n", output.toString(StandardCharsets.UTF_8));
    }

    @Test
    void summaryAliasPrintsZeroDifferences() throws Exception {
        Path directory = Files.createTempDirectory("jsondiff-main-test");
        Path left = directory.resolve("left.json");
        Path right = directory.resolve("right.json");
        Files.writeString(left, "{\"x\":1}", StandardCharsets.UTF_8);
        Files.writeString(right, "{\"x\":1}", StandardCharsets.UTF_8);

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
        try {
            assertEquals(0, Main.run(new String[]{"--count", left.toString(), right.toString()}));
        } finally {
            System.setOut(previous);
        }
        assertEquals("0 differences\n", output.toString(StandardCharsets.UTF_8));
    }
}
