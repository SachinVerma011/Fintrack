package com.expensetracker.service;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.security.SecureTokenGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AsyncAuthenticationServiceTest {

    private AuthenticationTaskExecutor executor;
    private RegistrationEmailService registration;
    private PasswordRecoveryService recovery;
    private ResendVerificationService verification;
    private ResendEmailService email;
    private AsyncAuthenticationService service;

    private static final String EMAIL = "test@example.com";

    @BeforeEach
    void setup() {

        executor = mock(AuthenticationTaskExecutor.class);
        registration = mock(RegistrationEmailService.class);
        recovery = mock(PasswordRecoveryService.class);
        verification = mock(ResendVerificationService.class);
        email = mock(ResendEmailService.class);

        service = new AsyncAuthenticationService(
                executor,
                registration,
                recovery,
                verification,
                email,
                new SecureTokenGenerator());

        when(email.isEnabled()).thenReturn(true);

        when(registration.validatedBaseUrl())
                .thenReturn("https://fintrack.example");

        when(executor.submit(any(Runnable.class)))
                .thenReturn(true);
    }

    private Runnable queuedTask() {

        ArgumentCaptor<Runnable> captor =
                ArgumentCaptor.forClass(Runnable.class);

        verify(executor).submit(captor.capture());

        return captor.getValue();
    }

    private RegistrationDto registrationForm() {

        RegistrationDto dto = new RegistrationDto();

        dto.setName("Test User");
        dto.setEmail(EMAIL);
        dto.setPassword("SubmittedPassword123");
        dto.setConfirmPassword("SubmittedPassword123");

        return dto;
    }

    @Test
    void resetLookupIsDeferred() {

        assertTrue(service.requestPasswordReset(EMAIL));

        verifyNoInteractions(recovery);

        verify(email, never())
                .sendPasswordResetEmail(
                    anyString(), anyString());
    }

    @Test
    void knownAccountReceivesResetEmailInWorker() {

        when(recovery.requestResetToken(EMAIL))
                .thenReturn(Optional.of("reset-token"));

        service.requestPasswordReset(EMAIL);

        queuedTask().run();

        verify(email).sendPasswordResetEmail(
                EMAIL,
                "https://fintrack.example/reset-password?token=reset-token");
    }

    @Test
    void unknownAccountIsAlsoQueued() {

        when(recovery.requestResetToken(EMAIL))
                .thenReturn(Optional.empty());

        assertTrue(service.requestPasswordReset(EMAIL));

        queuedTask().run();

        verify(recovery).requestResetToken(EMAIL);

        verify(email, never())
                .sendPasswordResetEmail(
                    anyString(), anyString());
    }

    @Test
    void resendLookupIsDeferred() {

        assertTrue(service.resendVerification(EMAIL));

        verifyNoInteractions(verification);
    }

    @Test
    void resendWorkerSendsVerificationEmail() {

        when(verification.renewToken(EMAIL))
                .thenReturn(Optional.of("verify-token"));

        service.resendVerification(
                " TEST@EXAMPLE.COM ");

        queuedTask().run();

        verify(email).sendVerificationEmail(
                EMAIL,
                "https://fintrack.example/verify-email?token=verify-token");
    }

    @Test
    void unknownResendAccountDoesNotReceiveEmail() {

        when(verification.renewToken(EMAIL))
                .thenReturn(Optional.empty());

        assertTrue(service.resendVerification(EMAIL));

        queuedTask().run();

        verify(email, never())
                .sendVerificationEmail(
                    anyString(), anyString());
    }

    @Test
    void invalidEmailDoesNotEnterQueue() {

        assertFalse(service.requestPasswordReset("invalid"));

        assertFalse(service.resendVerification(null));

        verifyNoInteractions(executor, recovery, verification);
    }

    @Test
    void disabledEmailDoesNotEnterQueue() {

        when(email.isEnabled()).thenReturn(false);

        assertFalse(service.requestPasswordReset(EMAIL));

        assertFalse(service.resendVerification(EMAIL));

        verifyNoInteractions(executor, recovery, verification);
    }

    @Test
    void saturatedQueueDoesNotPerformAccountLookup() {

        when(executor.submit(any(Runnable.class)))
                .thenReturn(false);

        assertFalse(service.requestPasswordReset(EMAIL));

        assertFalse(service.resendVerification(EMAIL));

        verifyNoInteractions(recovery, verification);
    }

    @Test
    void registrationIsDeferred() {

        assertTrue(service.register(registrationForm()));

        verify(registration, never())
                .register(any(RegistrationDto.class));
    }

    @Test
    void registrationUsesRandomTemporaryPassword() {

        RegistrationDto submitted = registrationForm();

        service.register(submitted);

        queuedTask().run();

        ArgumentCaptor<RegistrationDto> captor =
                ArgumentCaptor.forClass(RegistrationDto.class);

        verify(registration).register(captor.capture());

        RegistrationDto pending = captor.getValue();

        assertNotSame(submitted, pending);

        assertEquals(EMAIL, pending.getEmail());

        assertEquals("Test User", pending.getName());

        assertNotEquals(
                submitted.getPassword(),
                pending.getPassword());

        assertEquals(
                pending.getPassword(),
                pending.getConfirmPassword());

        assertTrue(new SecureTokenGenerator()
                .isValidFormat(pending.getPassword()));
    }

    @Test
    void mismatchedPasswordIsRejectedBeforeQueueing() {

        RegistrationDto dto = registrationForm();

        dto.setConfirmPassword("DifferentPassword123");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.register(dto));

        verifyNoInteractions(executor);
    }

    @Test
    void registrationQueueRejectionDoesNotCreateAccount() {

        when(executor.submit(any(Runnable.class)))
                .thenReturn(false);

        assertFalse(service.register(registrationForm()));

        verify(registration, never())
                .register(any(RegistrationDto.class));
    }

    @Test
    void registrationRejectsDisabledEmailBeforeQueueing() {

        when(email.isEnabled()).thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.register(registrationForm()));

        verifyNoInteractions(executor);
    }
}