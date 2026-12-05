package com.expensetracker.security;

import com.expensetracker.entity.AccountToken;
import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecureTokenGeneratorTest {

    private final SecureTokenGenerator generator =
            new SecureTokenGenerator();

    @Test
    void generatesToken() {
        assertNotNull(generator.generate());
    }

    @Test
    void generatesCorrectLength() {
        assertEquals(43, generator.generate().length());
    }

    @Test
    void generatesUrlSafeToken() {
        assertTrue(generator.generate()
                .matches("[A-Za-z0-9_-]{43}"));
    }

    @Test
    void generatesUniqueTokens() {

        Set<String> tokens = new HashSet<>();

        for (int i = 0; i < 1000; i++) {
            assertTrue(tokens.add(generator.generate()));
        }
    }

    @Test
    void acceptsGeneratedTokenFormat() {
        assertTrue(generator.isValidFormat(
                generator.generate()));
    }

    @Test
    void rejectsNullToken() {
        assertFalse(generator.isValidFormat(null));
    }

    @Test
    void rejectsEmptyToken() {
        assertFalse(generator.isValidFormat(""));
    }

    @Test
    void rejectsInvalidCharacters() {
        assertFalse(generator.isValidFormat(
                "!".repeat(43)));
    }

    @Test
    void rejectsIncorrectLength() {
        assertFalse(generator.isValidFormat(
                "A".repeat(42)));
    }

    @Test
    void producesSha256Hash() {

        String hash = generator.hash(
                generator.generate());

        assertTrue(hash.matches("[0-9a-f]{64}"));
    }

    @Test
    void producesDeterministicHash() {

        String token = generator.generate();

        assertEquals(
                generator.hash(token),
                generator.hash(token));
    }

    @Test
    void differentTokensProduceDifferentHashes() {

        assertNotEquals(
                generator.hash(generator.generate()),
                generator.hash(generator.generate()));
    }

    @Test
    void rejectsInvalidHashInput() {

        assertThrows(
                IllegalArgumentException.class,
                () -> generator.hash("invalid"));
    }

    @Test
    void emailVerificationValidityIs24Hours() {

        assertEquals(
                Duration.ofHours(24),
                AccountTokenType.EMAIL_VERIFICATION
                        .getValidity());
    }

    @Test
    void passwordResetValidityIs15Minutes() {

        assertEquals(
                Duration.ofMinutes(15),
                AccountTokenType.PASSWORD_RESET
                        .getValidity());
    }

    @Test
    void tokenIsValidBeforeExpiration() {

        Instant now = Instant.now();

        AccountToken token = new AccountToken(
                new User(),
                generator.hash(generator.generate()),
                AccountTokenType.PASSWORD_RESET,
                now,
                now.plusSeconds(900));

        assertTrue(token.isValid(now.plusSeconds(899)));
    }

    @Test
    void tokenExpiresAtExactDeadline() {

        Instant now = Instant.now();

        AccountToken token = new AccountToken(
                new User(),
                generator.hash(generator.generate()),
                AccountTokenType.PASSWORD_RESET,
                now,
                now.plusSeconds(900));

        assertTrue(token.isExpired(now.plusSeconds(900)));
        assertFalse(token.isValid(now.plusSeconds(900)));
    }

    @Test
    void rejectsInvalidExpiration() {

        Instant now = Instant.now();

        assertThrows(
                IllegalArgumentException.class,
                () -> new AccountToken(
                    new User(),
                    generator.hash(generator.generate()),
                    AccountTokenType.PASSWORD_RESET,
                    now,
                    now.minusSeconds(1)
                ));
    }
}