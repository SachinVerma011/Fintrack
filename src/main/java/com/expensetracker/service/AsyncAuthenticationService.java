package com.expensetracker.service;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.security.SecureTokenGenerator;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Objects;
import java.nio.charset.StandardCharsets;

@Service
public class AsyncAuthenticationService {

    private final AuthenticationTaskExecutor executor;
    private final RegistrationEmailService registration;
    private final PasswordRecoveryService recovery;
    private final ResendVerificationService verification;
    private final ResendEmailService emailService;
    private final SecureTokenGenerator generator;

    public AsyncAuthenticationService(
            AuthenticationTaskExecutor executor,
            RegistrationEmailService registration,
            PasswordRecoveryService recovery,
            ResendVerificationService verification,
            ResendEmailService emailService,
            SecureTokenGenerator generator) {

        this.executor = Objects.requireNonNull(executor);
        this.registration = Objects.requireNonNull(registration);
        this.recovery = Objects.requireNonNull(recovery);
        this.verification = Objects.requireNonNull(verification);
        this.emailService = Objects.requireNonNull(emailService);
        this.generator = Objects.requireNonNull(generator);
    }

    public boolean register(RegistrationDto submitted) {

        Objects.requireNonNull(submitted);

        String password = submitted.getPassword();

        if (password == null ||
                password.isBlank() ||
                password.length() < 8 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Enter a valid password.");
        }

        if (!password.equals(
                submitted.getConfirmPassword())) {

            throw new IllegalArgumentException(
                    "Passwords do not match.");
        }

        String email = normalizeEmail(submitted.getEmail());
        String name = submitted.getName();

        if (email == null ||
                name == null ||
                name.isBlank() ||
                name.trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Enter valid registration details.");
        }

        if (!emailService.isEnabled()) {

            throw new IllegalArgumentException(
                    "Registration is temporarily unavailable.");
        }

        registration.validatedBaseUrl();

        String normalizedName = name.trim();

        // Do not capture the submitted DTO or raw password
        // in the background task.

        return executor.submit(() -> {

            RegistrationDto pending = new RegistrationDto();

            String temporaryPassword = generator.generate();

            pending.setName(normalizedName);
            pending.setEmail(email);
            pending.setPassword(temporaryPassword);
            pending.setConfirmPassword(temporaryPassword);

            registration.register(pending);
        });
    }

    public boolean requestPasswordReset(String email) {

        String normalized = normalizeEmail(email);

        if (normalized == null ||
                !emailService.isEnabled()) {

            return false;
        }

        return executor.submit(() -> {

            String baseUrl =
                    registration.validatedBaseUrl();

            recovery.requestResetToken(normalized)
                    .ifPresent(token ->
                        emailService.sendPasswordResetEmail(
                            normalized,
                            baseUrl + "/reset-password?token="
                                + token));
        });
    }

    public boolean resendVerification(String email) {

        String normalized = normalizeEmail(email);

        if (normalized == null ||
                !emailService.isEnabled()) {

            return false;
        }

        return executor.submit(() -> {

            String baseUrl =
                    registration.validatedBaseUrl();

            verification.renewToken(normalized)
                    .ifPresent(token ->
                        emailService.sendVerificationEmail(
                            normalized,
                            baseUrl + "/verify-email?token="
                                + token));
        });
    }

    private static String normalizeEmail(String email) {

        if (email == null ||
                email.isBlank() ||
                email.length() > 254) {

            return null;
        }

        String normalized =
                email.trim().toLowerCase(Locale.ROOT);

        if (!normalized.matches(
                "[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")) {

            return null;
        }

        return normalized;
    }
}