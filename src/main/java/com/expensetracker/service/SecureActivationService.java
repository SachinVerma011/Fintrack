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
public class SecureActivationService {

    private final UserRepository users;
    private final AccountTokenRepository repository;
    private final AccountTokenService tokens;
    private final SecureTokenGenerator generator;
    private final PasswordEncoder encoder;

    public SecureActivationService(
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
    public boolean activate(
            String token,
            String name,
            String password,
            String confirmation) {

        validateCredentials(name, password, confirmation);

        if (!generator.isValidFormat(token)) {
            return false;
        }

        AccountTokenType type =
                AccountTokenType.EMAIL_VERIFICATION;

        Optional<Long> owner =
                repository.findTokenOwnerId(
                        generator.hash(token), type);

        if (owner.isEmpty()) {
            return false;
        }

        Long userId = owner.get();

        // Lock the user before changing any token.

        Optional<User> locked =
                users.findByIdForUpdate(userId);

        if (locked.isEmpty() ||
                locked.get().isEmailVerified()) {

            return false;
        }

        if (!tokens.isValid(token, type)) {
            return false;
        }

        String encoded = encoder.encode(password);

        Optional<Long> consumed =
                tokens.consumeToken(token, type);

        if (consumed.isEmpty()) {
            return false;
        }

        if (!userId.equals(consumed.get())) {

            throw new IllegalStateException(
                    "Token ownership mismatch.");
        }

        // Token consumption clears the persistence context.
        // The database lock remains until transaction completion.

        User user = users.findById(userId)
                .orElseThrow(() ->
                    new IllegalStateException(
                        "Account unavailable."));

        if (user.isEmailVerified()) {

            throw new IllegalStateException(
                    "Account state changed.");
        }

        user.setName(name.trim());
        user.setPassword(encoded);
        user.setEmailVerified(true);

        users.saveAndFlush(user);

        tokens.revokeTokens(
                userId,
                AccountTokenType.EMAIL_VERIFICATION);

        tokens.revokeTokens(
                userId,
                AccountTokenType.PASSWORD_RESET);

        return true;
    }

    private void validateCredentials(
            String name,
            String password,
            String confirmation) {

        if (name == null ||
                name.isBlank() ||
                name.trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Enter a valid name.");
        }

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