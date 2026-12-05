package com.expensetracker.service;

import com.expensetracker.entity.AccountToken;
import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.security.SecureTokenGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AccountTokenServiceTest {

    private AccountTokenRepository repository;
    private SecureTokenGenerator generator;
    private AccountTokenService service;
    private User user;

    private final AccountTokenType type =
            AccountTokenType.PASSWORD_RESET;

    @BeforeEach
    void setup() {

        repository = mock(AccountTokenRepository.class);
        generator = new SecureTokenGenerator();

        service = new AccountTokenService(
                repository, generator);

        user = mock(User.class);

        when(user.getId()).thenReturn(1L);
    }

    private AccountToken validToken(String raw) {

        Instant now = Instant.now();

        return new AccountToken(
                user,
                generator.hash(raw),
                type,
                now.minusSeconds(10),
                now.plusSeconds(900)
        );
    }

    @Test
    void issuesSecureToken() {

        String raw = service.issueToken(user, type);

        assertTrue(generator.isValidFormat(raw));

        verify(repository).save(
                any(AccountToken.class));
    }

    @Test
    void storesHashInsteadOfRawToken() {

        String raw = service.issueToken(user, type);

        ArgumentCaptor<AccountToken> captor =
                ArgumentCaptor.forClass(AccountToken.class);

        verify(repository).save(captor.capture());

        AccountToken stored = captor.getValue();

        assertEquals(
                generator.hash(raw),
                stored.getTokenHash());

        assertNotEquals(raw, stored.getTokenHash());
    }

    @Test
    void rejectsUnsavedUser() {

        when(user.getId()).thenReturn(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.issueToken(user, type));

        verifyNoInteractions(repository);
    }

    @Test
    void validatesActiveToken() {

        String raw = generator.generate();

        when(repository.findByTokenHashAndTokenType(
                generator.hash(raw), type))
                .thenReturn(Optional.of(validToken(raw)));

        assertTrue(service.isValid(raw, type));
    }

    @Test
    void rejectsMalformedToken() {

        assertFalse(service.isValid("invalid", type));

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsUnknownToken() {

        String raw = generator.generate();

        when(repository.findByTokenHashAndTokenType(
                generator.hash(raw), type))
                .thenReturn(Optional.empty());

        assertFalse(service.isValid(raw, type));
    }

    @Test
    void rejectsExpiredToken() {

        String raw = generator.generate();
        Instant now = Instant.now();

        AccountToken expired = new AccountToken(
                user,
                generator.hash(raw),
                type,
                now.minusSeconds(1000),
                now.minusSeconds(100)
        );

        when(repository.findByTokenHashAndTokenType(
                generator.hash(raw), type))
                .thenReturn(Optional.of(expired));

        assertFalse(service.isValid(raw, type));
    }

    @Test
    void consumesTokenSuccessfully() {

        String raw = generator.generate();
        String hash = generator.hash(raw);

        when(repository.findByTokenHashAndTokenType(
                hash, type))
                .thenReturn(Optional.of(validToken(raw)));

        when(repository.consumeToken(
                eq(hash), eq(type), any(Instant.class)))
                .thenReturn(1);

        assertEquals(
                Optional.of(1L),
                service.consumeToken(raw, type));
    }

    @Test
    void rejectsTokenWhenAtomicUpdateFails() {

        String raw = generator.generate();
        String hash = generator.hash(raw);

        when(repository.findByTokenHashAndTokenType(
                hash, type))
                .thenReturn(Optional.of(validToken(raw)));

        when(repository.consumeToken(
                eq(hash), eq(type), any(Instant.class)))
                .thenReturn(0);

        assertTrue(
                service.consumeToken(raw, type).isEmpty());
    }

    @Test
    void revokesUserTokens() {

        when(repository.deleteTokensForUser(1L, type))
                .thenReturn(2);

        assertEquals(2, service.revokeTokens(1L, type));

        verify(repository).deleteTokensForUser(1L, type);
    }
}