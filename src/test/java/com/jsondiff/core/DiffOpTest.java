package com.jsondiff.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiffOpTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void normalizesNullPath() {
        DiffOp op = new DiffOp(
                DiffOp.Type.REPLACE,
                null,
                mapper.valueToTree(1),
                mapper.valueToTree(2));
        assertEquals("", op.path);
    }
}
