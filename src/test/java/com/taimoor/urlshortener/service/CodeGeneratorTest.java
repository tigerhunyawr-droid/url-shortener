package com.taimoor.urlshortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CodeGeneratorTest {

    private final CodeGenerator generator = new CodeGenerator();

    @Test
    void generatesCodeOfRequestedLength() {
        assertEquals(6, generator.generate(6).length());
        assertEquals(10, generator.generate(10).length());
    }

    @Test
    void usesOnlyBase62Characters() {
        String code = generator.generate(200);
        assertTrue(code.matches("[A-Za-z0-9]+"),
                "code must contain only base62 characters, got: " + code);
    }

    @Test
    void generatesUniqueCodes() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            assertTrue(codes.add(generator.generate(6)), "duplicate code generated");
        }
    }

    @Test
    void rejectsNonPositiveLength() {
        assertThrows(IllegalArgumentException.class, () -> generator.generate(0));
    }
}
