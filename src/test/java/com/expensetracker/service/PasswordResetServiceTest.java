package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.security.SecureTokenGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordResetServiceTest {

    private UserRepository users;
    private AccountTokenRepository repository;
    private AccountTokenService tokens;
    private SecureTokenGenerator generator;
    private PasswordEncoder encoder;
    private PasswordResetService service;

    private User user;
    private String token;

    private static final String PASSWORD =
            "NewSecurePassword123";

    private static final AccountTokenType TYPE =
            AccountTokenType.PASSWORD_RESET;

    @BeforeEach
    void setup() {

        users = mock(UserRepository.class);
        repository = mock(AccountTokenRepository.class);
        tokens = mock(AccountTokenService.class);
        encoder = mock(PasswordEncoder.class);

        generator = new SecureTokenGenerator();

        service = new PasswordResetService(
                users,
                repository,
                tokens,
                generator,
                encoder);

        token = generator.generate();

        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
        user.setName("Test User");
        user.setPassword("old-password-hash");
        user.setEmailVerified(true);
    }

    private void eligibleAccount() {

        when(repository.findTokenOwnerId(
                generator.hash(token), TYPE))
                .thenReturn(Optional.of(1L));

        when(users.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(tokens.isValid(token, TYPE))
                .thenReturn(true);

        when(tokens.consumeToken(token, TYPE))
                .thenReturn(Optional.of(1L));

        when(users.findById(1L))
                .thenReturn(Optional.of(user));

        when(encoder.encode(PASSWORD))
                .thenReturn("new-password-hash");
    }

    @Test
    void resetsPasswordSuccessfully() {

        eligibleAccount();

        assertTrue(service.resetPassword(
                token, PASSWORD, PASSWORD));

        assertEquals(
                "new-password-hash",
                user.getPassword());

        verify(users).saveAndFlush(user);
    }

    @Test
    void preservesAccountIdentity() {

        eligibleAccount();

        service.resetPassword(
                token, PASSWORD, PASSWORD);

        assertEquals("Test User", user.getName());

        assertEquals(
                "test@example.com", user.getEmail());

        assertTrue(user.isEmailVerified());
    }

    @Test
    void locksAccountBeforeConsumingToken() {

        eligibleAccount();

        service.resetPassword(
                token, PASSWORD, PASSWORD);

        InOrder order = inOrder(users, tokens);

        order.verify(users).findByIdForUpdate(1L);
        order.verify(tokens).isValid(token, TYPE);
        order.verify(tokens).consumeToken(token, TYPE);
        order.verify(users).findById(1L);
        order.verify(users).saveAndFlush(user);
    }

    @Test
    void revokesRemainingAccountTokens() {

        eligibleAccount();

        service.resetPassword(
                token, PASSWORD, PASSWORD);

        verify(tokens).revokeTokens(1L, TYPE);

        verify(tokens).revokeTokens(
                1L,
                AccountTokenType.EMAIL_VERIFICATION);
    }

    @Test
    void rejectsMalformedToken() {

        assertFalse(service.resetPassword(
                "invalid", PASSWORD, PASSWORD));

        verifyNoInteractions(
                users, repository, tokens, encoder);
    }

    @Test
    void rejectsUnknownToken() {

        when(repository.findTokenOwnerId(
                generator.hash(token), TYPE))
                .thenReturn(Optional.empty());

        assertFalse(service.resetPassword(
                token, PASSWORD, PASSWORD));

        verifyNoInteractions(users, tokens, encoder);
    }

    @Test
    void rejectsUnverifiedAccount() {

        eligibleAccount();

        user.setEmailVerified(false);

        assertFalse(service.resetPassword(
                token, PASSWORD, PASSWORD));

        verify(tokens, never())
                .consumeToken(anyString(), any());
    }

    @Test
    void rejectsExpiredToken() {

        eligibleAccount();

        when(tokens.isValid(token, TYPE))
                .thenReturn(false);

        assertFalse(service.resetPassword(
                token, PASSWORD, PASSWORD));

        verifyNoInteractions(encoder);
    }

    @Test
    void rejectsAlreadyConsumedToken() {

        eligibleAccount();

        when(tokens.consumeToken(token, TYPE))
                .thenReturn(Optional.empty());

        assertFalse(service.resetPassword(
                token, PASSWORD, PASSWORD));

        assertEquals(
                "old-password-hash",
                user.getPassword());

        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void rejectsShortPassword() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.resetPassword(
                        token, "123", "123"));

        verifyNoInteractions(users, tokens, encoder);
    }

    @Test
    void rejectsPasswordMismatch() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.resetPassword(
                        token, PASSWORD, "different"));

        verifyNoInteractions(users, tokens, encoder);
    }

    @Test
    void rejectsOversizedUtf8Password() {

        String oversized = "\u00e9".repeat(40);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.resetPassword(
                        token, oversized, oversized));

        verifyNoInteractions(users, tokens, encoder);
    }
}