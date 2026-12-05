package com.expensetracker.service;

import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.entity.User;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.security.SecureTokenGenerator;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final AccountTokenType TYPE =
            AccountTokenType.PASSWORD_RESET;

    private final UserRepository users;
    private final AccountTokenRepository repository;
    private final AccountTokenService tokens;
    private final SecureTokenGenerator generator;
    private final PasswordEncoder encoder;

    public PasswordResetService(
            UserRepository users,
            AccountTokenRepository repository,
            AccountTokenService tokens,
            SecureTokenGenerator generator,
            PasswordEncoder encoder) {

        this.users = users;
        this.repository = repository;
        this.tokens = tokens;
        this.generator = generator;
        this.encoder = encoder;
    }

    @Transactional
    public boolean resetPassword(
            String rawToken,
            String password,
            String confirmation) {

        validatePassword(password, confirmation);

        if (!generator.isValidFormat(rawToken)) {
            return false;
        }

        Optional<Long> owner =
                repository.findTokenOwnerId(
                        generator.hash(rawToken), TYPE);

        if (owner.isEmpty()) {
            return false;
        }

        Long userId = owner.get();

        // Use the same lock order as token issuance.

        Optional<User> locked =
                users.findByIdForUpdate(userId);

        if (locked.isEmpty() ||
                !locked.get().isEmailVerified()) {

            return false;
        }

        if (!tokens.isValid(rawToken, TYPE)) {
            return false;
        }

        String encodedPassword =
                encoder.encode(password);

        Optional<Long> consumed =
                tokens.consumeToken(rawToken, TYPE);

        if (consumed.isEmpty()) {
            return false;
        }

        if (!userId.equals(consumed.get())) {

            throw new IllegalStateException(
                    "Token ownership mismatch.");
        }

        // Token consumption clears the persistence context.
        // Reload the account while retaining its database lock.

        User user = users.findById(userId)
                .orElseThrow(() ->
                    new IllegalStateException(
                        "Account unavailable."));

        if (!user.isEmailVerified()) {

            throw new IllegalStateException(
                    "Account state changed.");
        }

        user.setPassword(encodedPassword);

        users.saveAndFlush(user);

        tokens.revokeTokens(
                userId,
                AccountTokenType.PASSWORD_RESET);

        tokens.revokeTokens(
                userId,
                AccountTokenType.EMAIL_VERIFICATION);

        return true;
    }

    private void validatePassword(
            String password,
            String confirmation) {

        if (password == null ||
                password.isBlank() ||
                password.length() < 8 ||
                password.getBytes(
                    StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters and at most 72 UTF-8 bytes.");
        }

        if (!password.equals(confirmation)) {

            throw new IllegalArgumentException(
                    "Passwords do not match.");
        }
    }
}