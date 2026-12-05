package com.expensetracker.controller;

import com.expensetracker.service.PasswordRecoveryService;
import com.expensetracker.service.RegistrationEmailService;
import com.expensetracker.service.ResendEmailService;
import com.expensetracker.service.EmailDeliveryException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgotPasswordControllerTest {

    private PasswordRecoveryService recovery;
    private RegistrationEmailService registration;
    private ResendEmailService emailService;
    private ForgotPasswordController controller;
    private MockHttpServletResponse response;

    private static final String EMAIL = "test@example.com";

    private static final String RESULT =
            "redirect:/login?resetRequested";

    @BeforeEach
    void setup() {

        recovery = mock(PasswordRecoveryService.class);
        registration = mock(RegistrationEmailService.class);
        emailService = mock(ResendEmailService.class);

        var executor = mock(
                com.expensetracker.service.AuthenticationTaskExecutor.class);

        when(executor.submit(any(Runnable.class)))
                .thenAnswer(invocation -> {

                    Runnable task = invocation.getArgument(0);

                    try {
                        task.run();
                    } catch (RuntimeException ignored) {
                        // Simulate background worker failure isolation.
                    }

                    return true;
                });

        var workflow =
                new com.expensetracker.service.AsyncAuthenticationService(
                    executor,
                    registration,
                    recovery,
                    mock(com.expensetracker.service.ResendVerificationService.class),
                    emailService,
                    new com.expensetracker.security.SecureTokenGenerator());

        controller = new ForgotPasswordController(workflow);

        response = new MockHttpServletResponse();

        when(emailService.isEnabled()).thenReturn(true);

        when(registration.validatedBaseUrl())
                .thenReturn("https://fintrack.example");
    }

    @Test
    void rendersPage() {

        assertEquals(
                "forgot-password",
                controller.page(response));
    }

    @Test
    void disablesCaching() {

        controller.page(response);

        assertEquals(
                "no-store",
                response.getHeader("Cache-Control"));
    }

    @Test
    void protectsReferrer() {

        controller.page(response);

        assertEquals(
                "no-referrer",
                response.getHeader("Referrer-Policy"));
    }

    @Test
    void preventsIndexing() {

        controller.page(response);

        assertEquals(
                "noindex, nofollow",
                response.getHeader("X-Robots-Tag"));
    }

    @Test
    void sendsResetEmail() {

        when(recovery.requestResetToken(EMAIL))
                .thenReturn(Optional.of("reset-token"));

        assertEquals(
                RESULT,
                controller.requestReset(EMAIL, response));

        verify(emailService).sendPasswordResetEmail(
                EMAIL,
                "https://fintrack.example/reset-password?token=reset-token");
    }

    @Test
    void normalizesEmail() {

        when(recovery.requestResetToken(EMAIL))
                .thenReturn(Optional.empty());

        controller.requestReset(
                " TEST@EXAMPLE.COM ", response);

        verify(recovery).requestResetToken(EMAIL);
    }

    @Test
    void handlesUnknownAccountGenerically() {

        when(recovery.requestResetToken(EMAIL))
                .thenReturn(Optional.empty());

        assertEquals(
                RESULT,
                controller.requestReset(EMAIL, response));

        verify(emailService, never())
                .sendPasswordResetEmail(
                    anyString(), anyString());
    }

    @Test
    void rejectsInvalidEmail() {

        assertEquals(
                RESULT,
                controller.requestReset("invalid", response));

        verifyNoInteractions(recovery);
    }

    @Test
    void rejectsOversizedEmail() {

        assertEquals(
                RESULT,
                controller.requestReset(
                    "a".repeat(255), response));

        verifyNoInteractions(recovery);
    }

    @Test
    void handlesDisabledEmail() {

        when(emailService.isEnabled()).thenReturn(false);

        assertEquals(
                RESULT,
                controller.requestReset(EMAIL, response));

        verifyNoInteractions(recovery);
    }

    @Test
    void handlesProviderFailure() {

        when(recovery.requestResetToken(EMAIL))
                .thenReturn(Optional.of("reset-token"));

        doThrow(new EmailDeliveryException(
                "Provider unavailable"))
                .when(emailService)
                .sendPasswordResetEmail(
                    anyString(), anyString());

        assertEquals(
                RESULT,
                controller.requestReset(EMAIL, response));
    }

    @Test
    void rejectsInvalidPublicUrl() {

        when(registration.validatedBaseUrl())
                .thenThrow(new IllegalArgumentException(
                    "Invalid configuration"));

        assertEquals(
                RESULT,
                controller.requestReset(EMAIL, response));

        verifyNoInteractions(recovery);
    }
}