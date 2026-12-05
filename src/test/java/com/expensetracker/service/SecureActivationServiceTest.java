package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.security.SecureTokenGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecureActivationServiceTest {

    private UserRepository users;
    private AccountTokenRepository repository;
    private AccountTokenService tokens;
    private SecureTokenGenerator generator;
    private PasswordEncoder encoder;
    private SecureActivationService service;

    private User user;
    private String token;

    private final AccountTokenType type =
            AccountTokenType.EMAIL_VERIFICATION;

    private final String password =
            "NewPassword123";

    @BeforeEach
    void setup() {

        users = mock(UserRepository.class);
        repository = mock(AccountTokenRepository.class);
        tokens = mock(AccountTokenService.class);
        encoder = mock(PasswordEncoder.class);

        generator = new SecureTokenGenerator();

        service = new SecureActivationService(
                users,
                repository,
                tokens,
                generator,
                encoder);

        token = generator.generate();

        user = new User();
        user.setId(1L);
        user.setName("Old Name");
        user.setPassword("old-password-hash");
    }

    private void eligibleAccount() {

        when(repository.findTokenOwnerId(
                generator.hash(token), type))
                .thenReturn(Optional.of(1L));

        when(users.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(tokens.isValid(token, type))
                .thenReturn(true);

        when(tokens.consumeToken(token, type))
                .thenReturn(Optional.of(1L));

        when(users.findById(1L))
                .thenReturn(Optional.of(user));

        when(encoder.encode(password))
                .thenReturn("new-password-hash");
    }

    @Test
    void activatesAccount() {

        eligibleAccount();

        assertTrue(service.activate(
                token, "New Name", password, password));

        assertTrue(user.isEmailVerified());

        verify(users).saveAndFlush(user);
    }

    @Test
    void replacesOriginalPassword() {

        eligibleAccount();

        service.activate(
                token, "New Name", password, password);

        assertEquals(
                "new-password-hash",
                user.getPassword());
    }

    @Test
    void replacesOriginalName() {

        eligibleAccount();

        service.activate(
                token, "New Name", password, password);

        assertEquals("New Name", user.getName());
    }

    @Test
    void revokesRemainingVerificationTokens() {

        eligibleAccount();

        service.activate(
                token, "New Name", password, password);

        verify(tokens).revokeTokens(1L, type);
    }

    @Test
    void revokesOutstandingPasswordResetTokens() {

        eligibleAccount();

        service.activate(
                token, "New Name", password, password);

        verify(tokens).revokeTokens(
                1L, AccountTokenType.PASSWORD_RESET);
    }

    @Test
    void rejectsMalformedToken() {

        assertFalse(service.activate(
                "invalid", "New Name", password, password));

        verifyNoInteractions(users, repository, tokens);
    }

    @Test
    void rejectsUnknownToken() {

        when(repository.findTokenOwnerId(
                generator.hash(token), type))
                .thenReturn(Optional.empty());

        assertFalse(service.activate(
                token, "New Name", password, password));

        verifyNoInteractions(users, tokens);
    }

    @Test
    void rejectsAlreadyVerifiedAccount() {

        eligibleAccount();

        user.setEmailVerified(true);

        assertFalse(service.activate(
                token, "New Name", password, password));

        verify(tokens, never())
                .consumeToken(anyString(), any());
    }

    @Test
    void rejectsExpiredToken() {

        eligibleAccount();

        when(tokens.isValid(token, type))
                .thenReturn(false);

        assertFalse(service.activate(
                token, "New Name", password, password));

        verifyNoInteractions(encoder);
    }

    @Test
    void rejectsConcurrentTokenConsumption() {

        eligibleAccount();

        when(tokens.consumeToken(token, type))
                .thenReturn(Optional.empty());

        assertFalse(service.activate(
                token, "New Name", password, password));

        assertFalse(user.isEmailVerified());

        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void rejectsShortPassword() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.activate(
                        token, "New Name", "123", "123"));

        verifyNoInteractions(users, tokens);
    }

    @Test
    void rejectsPasswordMismatch() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.activate(
                        token, "New Name", password, "different"));

        verifyNoInteractions(users, tokens);
    }

    @Test
    void rejectsOversizedUtf8Password() {

        String oversized = "\u00e9".repeat(40);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.activate(
                        token, "New Name", oversized, oversized));
    }

    @Test
    void rejectsBlankName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.activate(
                        token, " ", password, password));
    }
}