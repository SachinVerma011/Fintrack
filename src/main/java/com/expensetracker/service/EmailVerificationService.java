package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;

@Service
public class EmailVerificationService {

    private final UserRepository userRepository;
    private final AccountTokenService tokenService;

    @org.springframework.beans.factory.annotation.Autowired
    private ResendVerificationService resendVerification;

    public EmailVerificationService(
            UserRepository userRepository,
            AccountTokenService tokenService) {

        this.userRepository = userRepository;
        this.tokenService = tokenService;
    }

    @Transactional
    public String createVerificationToken(User user) {

        Objects.requireNonNull(user, "User is required.");

        if (user.getId() == null) {
            throw new IllegalArgumentException(
                    "Persisted user is required.");
        }

        User current = userRepository
                .findByIdForUpdate(user.getId())
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Account unavailable."));

        if (current.isEmailVerified()) {
            throw new IllegalArgumentException(
                    "Account already verified.");
        }

        return tokenService.issueToken(
                current,
                AccountTokenType.EMAIL_VERIFICATION);
    }

    public Optional<String> requestVerificationToken(
            String email) {

        return resendVerification.renewToken(email);
    }

    @Transactional(readOnly = true)
    public boolean isValidToken(String rawToken) {

        return tokenService.isValid(
                rawToken,
                AccountTokenType.EMAIL_VERIFICATION);
    }
}