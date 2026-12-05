package com.expensetracker.security;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Component
public class SecureTokenGenerator {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom =
            new SecureRandom();

    public String generate() {

        byte[] bytes = new byte[TOKEN_BYTES];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    public boolean isValidFormat(String token) {

        if (token == null ||
                !token.matches("[A-Za-z0-9_-]{43}")) {
            return false;
        }

        try {
            byte[] decoded =
                    Base64.getUrlDecoder().decode(token);

            return decoded.length == TOKEN_BYTES
                    && Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(decoded)
                        .equals(token);

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public String hash(String token) {

        if (!isValidFormat(token)) {
            throw new IllegalArgumentException(
                "Invalid account token."
            );
        }

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashed = digest.digest(
                token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hashed);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                "Token hashing unavailable.",
                exception
            );
        }
    }
}