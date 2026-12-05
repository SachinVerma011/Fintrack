package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
public class PasswordRecoveryService {

    private static final AccountTokenType TYPE =
            AccountTokenType.PASSWORD_RESET;

    private final UserRepository users;
    private final AccountTokenRepository repository;
    private final AccountTokenService tokens;

    public PasswordRecoveryService(
            UserRepository users,
            AccountTokenRepository repository,
            AccountTokenService tokens) {

        this.users = users;
        this.repository = repository;
        this.tokens = tokens;
    }

    @Transactional
    public Optional<String> requestResetToken(String email) {

        if (email == null ||
                email.isBlank() ||
                email.length() > 254) {

            return Optional.empty();
        }

        String normalized =
                email.trim().toLowerCase(Locale.ROOT);

        if (!normalized.matches(
                "[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")) {

            return Optional.empty();
        }

        Optional<User> result =
                users.findByEmailForUpdate(normalized);

        if (result.isEmpty()) {
            return Optional.empty();
        }

        User user = result.get();

        if (!user.isEmailVerified()) {
            return Optional.empty();
        }

        Long userId = user.getId();

        if (repository
                .existsByUserIdAndTokenTypeAndCreatedAtAfter(
                    userId,
                    TYPE,
                    Instant.now().minusSeconds(60))) {

            return Optional.empty();
        }

        tokens.revokeTokens(userId, TYPE);

        User current = users.findById(userId)
                .orElseThrow(() ->
                    new IllegalStateException(
                        "Account unavailable."));

        if (!current.isEmailVerified()) {
            return Optional.empty();
        }

        return Optional.of(
                tokens.issueToken(current, TYPE));
    }

    @Transactional(readOnly = true)
    public boolean isValidResetToken(String token) {

        return tokens.isValid(token, TYPE);
    }
}