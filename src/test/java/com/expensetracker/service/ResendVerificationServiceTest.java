package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.AccountTokenRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResendVerificationServiceTest {

    private UserRepository users;
    private AccountTokenService tokens;
    private AccountTokenRepository tokenRepository;
    private ResendVerificationService service;
    private User user;

    private final AccountTokenType type =
            AccountTokenType.EMAIL_VERIFICATION;

    @BeforeEach
    void setup() {

        users = mock(UserRepository.class);
        tokens = mock(AccountTokenService.class);

        tokenRepository = mock(AccountTokenRepository.class);

        service = new ResendVerificationService(
                users, tokens, tokenRepository);

        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
    }

    private void existingAccount() {

        when(users.findByEmailForUpdate(
                "test@example.com"))
                .thenReturn(Optional.of(user));

        when(users.findById(1L))
                .thenReturn(Optional.of(user));

        when(tokens.issueToken(user, type))
                .thenReturn("replacement-token");
    }

    @Test
    void renewsVerificationToken() {

        existingAccount();

        assertEquals(
                Optional.of("replacement-token"),
                service.renewToken("test@example.com"));
    }

    @Test
    void revokesOldTokensBeforeIssuingNewToken() {

        existingAccount();

        service.renewToken("test@example.com");

        InOrder order = inOrder(users, tokens);

        order.verify(users)
                .findByEmailForUpdate("test@example.com");

        order.verify(tokens)
                .revokeTokens(1L, type);

        order.verify(users).findById(1L);

        order.verify(tokens).issueToken(user, type);
    }

    @Test
    void normalizesEmailAddress() {

        existingAccount();

        assertTrue(service.renewToken(
                " TEST@EXAMPLE.COM ").isPresent());
    }

    @Test
    void rejectsNullEmail() {

        assertTrue(service.renewToken(null).isEmpty());

        verifyNoInteractions(users, tokens);
    }

    @Test
    void rejectsBlankEmail() {

        assertTrue(service.renewToken(" ").isEmpty());

        verifyNoInteractions(users, tokens);
    }

    @Test
    void rejectsOversizedEmail() {

        assertTrue(service.renewToken(
                "a".repeat(255)).isEmpty());

        verifyNoInteractions(users, tokens);
    }

    @Test
    void handlesUnknownAccount() {

        when(users.findByEmailForUpdate(
                "test@example.com"))
                .thenReturn(Optional.empty());

        assertTrue(service.renewToken(
                "test@example.com").isEmpty());

        verifyNoInteractions(tokens);
    }

    @Test
    void doesNotRenewVerifiedAccount() {

        user.setEmailVerified(true);

        when(users.findByEmailForUpdate(
                "test@example.com"))
                .thenReturn(Optional.of(user));

        assertTrue(service.renewToken(
                "test@example.com").isEmpty());

        verifyNoInteractions(tokens);
    }

    @Test
    void doesNotIssueTokenIfReloadedUserIsVerified() {

        User verified = new User();
        verified.setId(1L);
        verified.setEmailVerified(true);

        when(users.findByEmailForUpdate(
                "test@example.com"))
                .thenReturn(Optional.of(user));

        when(users.findById(1L))
                .thenReturn(Optional.of(verified));

        assertTrue(service.renewToken(
                "test@example.com").isEmpty());

        verify(tokens, never())
                .issueToken(any(), any());
    }

    @Test
    void failsIfAccountDisappears() {

        when(users.findByEmailForUpdate(
                "test@example.com"))
                .thenReturn(Optional.of(user));

        when(users.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.renewToken(
                        "test@example.com"));
    }

    @Test
    void recentTokenPreventsReplacement() {

        existingAccount();

        when(tokenRepository
                .existsByUserIdAndTokenTypeAndCreatedAtAfter(
                    eq(1L), eq(type),
                    any(java.time.Instant.class)))
                .thenReturn(true);

        assertTrue(service.renewToken(
                "test@example.com").isEmpty());

        verifyNoInteractions(tokens);
    }

    @Test
    void cooldownRepositoryIsMandatory() {

        assertThrows(
                NullPointerException.class,
                () -> new ResendVerificationService(
                    users, tokens, null));
    }

    @Test
    void malformedEmailDoesNotAccessDatabase() {

        assertTrue(service.renewToken(
                "invalid-email").isEmpty());

        verifyNoInteractions(
                users, tokens, tokenRepository);
    }
}