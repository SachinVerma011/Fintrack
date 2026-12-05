package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.AccountTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Service
public class ResendVerificationService {

    private static final AccountTokenType TYPE =
            AccountTokenType.EMAIL_VERIFICATION;

    private static final long COOLDOWN_SECONDS = 60;

    private final UserRepository users;
    private final AccountTokenService tokens;
    private final AccountTokenRepository tokenRepository;

    public ResendVerificationService(
            UserRepository users,
            AccountTokenService tokens,
            AccountTokenRepository tokenRepository) {

        this.users = Objects.requireNonNull(users);
        this.tokens = Objects.requireNonNull(tokens);
        this.tokenRepository =
                Objects.requireNonNull(tokenRepository);
    }

    @Transactional
    public Optional<String> renewToken(String email) {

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

        if (user.isEmailVerified()) {
            return Optional.empty();
        }

        Long userId = user.getId();

        Instant cutoff = Instant.now()
                .truncatedTo(ChronoUnit.MICROS)
                .minusSeconds(COOLDOWN_SECONDS);

        if (tokenRepository
                .existsByUserIdAndTokenTypeAndCreatedAtAfter(
                    userId, TYPE, cutoff)) {

            return Optional.empty();
        }

        tokens.revokeTokens(userId, TYPE);

        User current = users.findById(userId)
                .orElseThrow(() ->
                    new IllegalStateException(
                        "Account unavailable."));

        if (current.isEmailVerified()) {
            return Optional.empty();
        }

        return Optional.of(
                tokens.issueToken(current, TYPE));
    }
}