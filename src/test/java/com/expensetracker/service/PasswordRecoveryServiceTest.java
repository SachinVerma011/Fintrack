package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordRecoveryServiceTest {

    private UserRepository users;
    private AccountTokenRepository repository;
    private AccountTokenService tokens;
    private PasswordRecoveryService service;
    private User user;

    private static final String EMAIL = "test@example.com";

    private static final AccountTokenType TYPE =
            AccountTokenType.PASSWORD_RESET;

    @BeforeEach
    void setup() {

        users = mock(UserRepository.class);
        repository = mock(AccountTokenRepository.class);
        tokens = mock(AccountTokenService.class);

        service = new PasswordRecoveryService(
                users, repository, tokens);

        user = new User();
        user.setId(1L);
        user.setEmail(EMAIL);
        user.setEmailVerified(true);
    }

    private void eligibleAccount() {

        when(users.findByEmailForUpdate(EMAIL))
                .thenReturn(Optional.of(user));

        when(users.findById(1L))
                .thenReturn(Optional.of(user));

        when(tokens.issueToken(user, TYPE))
                .thenReturn("reset-token");
    }

    @Test
    void issuesResetToken() {

        eligibleAccount();

        assertEquals(
                Optional.of("reset-token"),
                service.requestResetToken(EMAIL));
    }

    @Test
    void normalizesEmail() {

        eligibleAccount();

        assertTrue(service.requestResetToken(
                " TEST@EXAMPLE.COM ").isPresent());

        verify(users).findByEmailForUpdate(EMAIL);
    }

    @Test
    void rejectsNullEmail() {

        assertTrue(service.requestResetToken(null).isEmpty());

        verifyNoInteractions(users, repository, tokens);
    }

    @Test
    void rejectsBlankEmail() {

        assertTrue(service.requestResetToken(" ").isEmpty());

        verifyNoInteractions(users, repository, tokens);
    }

    @Test
    void rejectsInvalidEmail() {

        assertTrue(service.requestResetToken(
                "invalid").isEmpty());

        verifyNoInteractions(users, repository, tokens);
    }

    @Test
    void rejectsOversizedEmail() {

        assertTrue(service.requestResetToken(
                "a".repeat(255)).isEmpty());

        verifyNoInteractions(users, repository, tokens);
    }

    @Test
    void handlesUnknownAccount() {

        when(users.findByEmailForUpdate(EMAIL))
                .thenReturn(Optional.empty());

        assertTrue(service.requestResetToken(EMAIL).isEmpty());

        verifyNoInteractions(repository, tokens);
    }

    @Test
    void rejectsUnverifiedAccount() {

        user.setEmailVerified(false);

        when(users.findByEmailForUpdate(EMAIL))
                .thenReturn(Optional.of(user));

        assertTrue(service.requestResetToken(EMAIL).isEmpty());

        verifyNoInteractions(repository, tokens);
    }

    @Test
    void enforcesCooldown() {

        eligibleAccount();

        when(repository
                .existsByUserIdAndTokenTypeAndCreatedAtAfter(
                    eq(1L), eq(TYPE), any(Instant.class)))
                .thenReturn(true);

        assertTrue(service.requestResetToken(EMAIL).isEmpty());

        verifyNoInteractions(tokens);
    }

    @Test
    void revokesOldTokensBeforeIssuingNewToken() {

        eligibleAccount();

        service.requestResetToken(EMAIL);

        InOrder order = inOrder(users, tokens);

        order.verify(users).findByEmailForUpdate(EMAIL);
        order.verify(tokens).revokeTokens(1L, TYPE);
        order.verify(users).findById(1L);
        order.verify(tokens).issueToken(user, TYPE);
    }

    @Test
    void preservesVerificationTokens() {

        eligibleAccount();

        service.requestResetToken(EMAIL);

        verify(tokens, never()).revokeTokens(
                1L, AccountTokenType.EMAIL_VERIFICATION);
    }

    @Test
    void handlesMissingReloadedAccount() {

        eligibleAccount();

        when(users.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.requestResetToken(EMAIL));

        verify(tokens, never()).issueToken(any(), any());
    }

    @Test
    void validatesActiveResetToken() {

        when(tokens.isValid("token", TYPE))
                .thenReturn(true);

        assertTrue(service.isValidResetToken("token"));
    }

    @Test
    void rejectsInvalidResetToken() {

        when(tokens.isValid("token", TYPE))
                .thenReturn(false);

        assertFalse(service.isValidResetToken("token"));
    }
}