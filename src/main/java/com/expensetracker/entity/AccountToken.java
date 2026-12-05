package com.expensetracker.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "account_tokens")
public class AccountToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(
        name = "token_hash",
        nullable = false,
        unique = true,
        length = 64
    )
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "token_type",
        nullable = false,
        length = 30
    )
    private AccountTokenType tokenType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected AccountToken() {
    }

    public AccountToken(
            User user,
            String tokenHash,
            AccountTokenType tokenType,
            Instant createdAt,
            Instant expiresAt) {

        this.user = Objects.requireNonNull(user);
        this.tokenType = Objects.requireNonNull(tokenType);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);

        if (tokenHash == null ||
                !tokenHash.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException(
                "Invalid token hash."
            );
        }

        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException(
                "Expiration must follow creation."
            );
        }

        this.tokenHash = tokenHash;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public AccountTokenType getTokenType() {
        return tokenType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isValid(Instant now) {
        return !isUsed()
                && !now.isBefore(createdAt)
                && !isExpired(now);
    }
}