package com.expensetracker.service;

import com.expensetracker.entity.AccountToken;
import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.security.SecureTokenGenerator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Service
public class AccountTokenService {

    private final AccountTokenRepository repository;
    private final SecureTokenGenerator generator;
    private final Clock clock;

    public AccountTokenService(
            AccountTokenRepository repository,
            SecureTokenGenerator generator) {

        this.repository = repository;
        this.generator = generator;
        this.clock = Clock.systemUTC();
    }

    @Transactional
    public String issueToken(
            User user,
            AccountTokenType type) {

        Objects.requireNonNull(user, "User is required.");
        Objects.requireNonNull(type, "Token type is required.");

        if (user.getId() == null) {
            throw new IllegalArgumentException(
                    "A persisted user is required.");
        }

        Instant now = clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);

        String rawToken = generator.generate();
        String hash = generator.hash(rawToken);

        repository.save(new AccountToken(
                user,
                hash,
                type,
                now,
                now.plus(type.getValidity())
        ));

        return rawToken;
    }

    @Transactional(readOnly = true)
    public boolean isValid(
            String rawToken,
            AccountTokenType type) {

        if (type == null ||
                !generator.isValidFormat(rawToken)) {
            return false;
        }

        Instant now = clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);

        return repository
                .findByTokenHashAndTokenType(
                        generator.hash(rawToken), type)
                .map(token -> token.isValid(now))
                .orElse(false);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Long> consumeToken(
            String rawToken,
            AccountTokenType type) {

        if (type == null ||
                !generator.isValidFormat(rawToken)) {
            return Optional.empty();
        }

        String hash = generator.hash(rawToken);
        Instant now = clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);

        Optional<AccountToken> result =
                repository.findByTokenHashAndTokenType(
                        hash, type);

        if (result.isEmpty()) {
            return Optional.empty();
        }

        AccountToken token = result.get();

        if (!token.isValid(now)) {
            return Optional.empty();
        }

        Long userId = token.getUser().getId();

        int updated = repository.consumeToken(
                hash, type, now);

        if (updated != 1) {
            return Optional.empty();
        }

        return Optional.of(userId);
    }

    @Transactional
    public int revokeTokens(
            Long userId,
            AccountTokenType type) {

        Objects.requireNonNull(userId);
        Objects.requireNonNull(type);

        return repository.deleteTokensForUser(
                userId, type);
    }

    @Transactional
    public int cleanupExpiredTokens() {

        return repository.deleteExpiredTokens(
                clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
    }
}