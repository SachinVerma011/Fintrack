package com.expensetracker.service;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.entity.User;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;

@Service
public class RegistrationEmailService {

    private final UserService users;
    private final EmailVerificationService verification;
    private final ResendEmailService email;

    @Value("${FINTRACK_PUBLIC_BASE_URL:}")
    private String publicBaseUrl;

    public RegistrationEmailService(
            UserService users,
            EmailVerificationService verification,
            ResendEmailService email) {

        this.users = users;
        this.verification = verification;
        this.email = email;
    }

    public void register(RegistrationDto dto) {

        String baseUrl = validatedBaseUrl();

        if (!email.isEnabled()) {

            throw new IllegalArgumentException(
                    "Registration is temporarily unavailable.");
        }

        User user;

        try {

            user = users.registerUser(dto);

        } catch (IllegalArgumentException exception) {

            if ("Email is already registered."
                    .equals(exception.getMessage())) {
                return;
            }

            throw exception;
        }

        var issued = verification.requestVerificationToken(
                user.getEmail());

        if (issued.isEmpty()) {
            return;
        }

        String token = issued.get();

        String link = baseUrl
                + "/verify-email?token="
                + token;

        try {

            email.sendVerificationEmail(
                    user.getEmail(), link);

        } catch (EmailDeliveryException exception) {

            // Keep the unverified account.
            // Recovery will use the resend endpoint.
            // Do not log the token or provider credentials.
        }
    }

    public String validatedBaseUrl() {

        if (publicBaseUrl == null ||
                publicBaseUrl.isBlank()) {

            throw new IllegalArgumentException(
                    "Registration is temporarily unavailable.");
        }

        try {

            URI uri = URI.create(publicBaseUrl.trim());

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getUserInfo() != null
                    || uri.getQuery() != null
                    || uri.getFragment() != null
                    || !(uri.getPath().isEmpty()
                        || "/".equals(uri.getPath()))) {

                throw new IllegalArgumentException();
            }

            return uri.toString().replaceAll("/+$", "");

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Registration is temporarily unavailable.");
        }
    }
}