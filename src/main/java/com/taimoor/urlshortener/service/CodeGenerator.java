package com.taimoor.urlshortener.service;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/**
 * Random short codes from the base62 alphabet ({@code a-zA-Z0-9}).
 * 6 characters give 62^6 ≈ 56.7 billion combinations, so collisions are
 * rare — and the service retries on the rare occasion one happens.
 */
@Component
public class CodeGenerator {

    static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private final SecureRandom random = new SecureRandom();

    public String generate(int length) {
        if (length < 1) {
            throw new IllegalArgumentException("Code length must be at least 1.");
        }
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
