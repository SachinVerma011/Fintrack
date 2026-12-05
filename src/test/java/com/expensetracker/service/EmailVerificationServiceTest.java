package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailVerificationServiceTest {

    private UserRepository repository;
    private AccountTokenService tokens;
    private EmailVerificationService service;
    private User user;

    private final AccountTokenType type =
            AccountTokenType.EMAIL_VERIFICATION;

    @BeforeEach
    void setup() {

        repository = mock(UserRepository.class);
        tokens = mock(AccountTokenService.class);

        service = new EmailVerificationService(
                repository, tokens);

        user = new User();
        user.setId(1L);
        user.setName("Test User");
        user.setEmail("test@example.com");
        user.setPassword("encoded-password");
    }

    @Test
    void newAccountIsUnverified() {

        assertFalse(new User().isEmailVerified());
    }

    @Test
    void createsVerificationToken() {

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(tokens.issueToken(user, type))
                .thenReturn("sample-token");

        assertEquals(
                "sample-token",
                service.createVerificationToken(user));
    }

    @Test
    void rejectsUnsavedAccount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createVerificationToken(
                        new User()));

        verifyNoInteractions(tokens);
    }

    @Test
    void rejectsVerifiedAccount() {

        user.setEmailVerified(true);

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createVerificationToken(user));

        verifyNoInteractions(tokens);
    }

    @Test
    void validatesActiveToken() {

        when(tokens.isValid("token", type))
                .thenReturn(true);

        assertTrue(service.isValidToken("token"));
    }

    @Test
    void rejectsInvalidToken() {

        when(tokens.isValid("token", type))
                .thenReturn(false);

        assertFalse(service.isValidToken("token"));
    }

    @Test
    void validationDoesNotActivateAccount() {

        when(tokens.isValid("token", type))
                .thenReturn(true);

        assertTrue(service.isValidToken("token"));
        assertFalse(user.isEmailVerified());

        verifyNoInteractions(repository);

        verify(tokens, never())
                .consumeToken(anyString(), any());
    }

    @Test
    void invalidTokenDoesNotModifyAccount() {

        when(tokens.isValid("token", type))
                .thenReturn(false);

        assertFalse(service.isValidToken("token"));
        assertFalse(user.isEmailVerified());

        verifyNoInteractions(repository);
    }

    @Test
    void productionBlocksUnverifiedAccount() {

        when(repository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        CustomUserDetailsService details =
                new CustomUserDetailsService(repository);

        ReflectionTestUtils.setField(
                details,
                "verificationRequired",
                true);

        assertFalse(details.loadUserByUsername(
                user.getEmail()).isEnabled());
    }

    @Test
    void productionAllowsVerifiedAccount() {

        user.setEmailVerified(true);

        when(repository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        CustomUserDetailsService details =
                new CustomUserDetailsService(repository);

        ReflectionTestUtils.setField(
                details,
                "verificationRequired",
                true);

        assertTrue(details.loadUserByUsername(
                user.getEmail()).isEnabled());
    }

    @Test
    void developmentPreservesExistingLogin() {

        when(repository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        CustomUserDetailsService details =
                new CustomUserDetailsService(repository);

        assertTrue(details.loadUserByUsername(
                user.getEmail()).isEnabled());
    }

    @Test
    void missingAccountCannotReceiveVerificationToken() {

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createVerificationToken(user));

        verifyNoInteractions(tokens);
    }

    @Test
    void obsoleteActivationMethodIsNotAvailable() {

        assertThrows(
                NoSuchMethodException.class,
                () -> EmailVerificationService.class
                    .getDeclaredMethod(
                        "verifyEmail", String.class));
    }

    @Test
    void tokenCreationDoesNotVerifyAccount() {

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(tokens.issueToken(user, type))
                .thenReturn("sample-token");

        service.createVerificationToken(user);

        assertFalse(user.isEmailVerified());

        verify(repository, never())
                .saveAndFlush(any(User.class));
    }

    @Test
    void productionIssuanceDelegatesToCooldownPolicy() {

        ResendVerificationService resend =
                mock(ResendVerificationService.class);

        ReflectionTestUtils.setField(
                service, "resendVerification", resend);

        when(resend.renewToken(user.getEmail()))
                .thenReturn(Optional.of("secure-token"));

        assertEquals(
                Optional.of("secure-token"),
                service.requestVerificationToken(
                    user.getEmail()));

        verifyNoInteractions(tokens, repository);
    }
}