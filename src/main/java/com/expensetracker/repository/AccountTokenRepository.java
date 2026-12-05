package com.expensetracker.repository;

import com.expensetracker.entity.AccountToken;
import com.expensetracker.entity.AccountTokenType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface AccountTokenRepository
        extends JpaRepository<AccountToken, Long> {

    @Query("""
        SELECT t.user.id FROM AccountToken t
        WHERE t.tokenHash = :hash
          AND t.tokenType = :type
        """)
    Optional<Long> findTokenOwnerId(
        @Param("hash") String hash,
        @Param("type") AccountTokenType type
    );

    boolean existsByUserIdAndTokenTypeAndCreatedAtAfter(
        Long userId,
        AccountTokenType tokenType,
        Instant createdAt
    );

    Optional<AccountToken> findByTokenHashAndTokenType(
            String tokenHash,
            AccountTokenType tokenType
    );

    @Modifying(
        clearAutomatically = true,
        flushAutomatically = true
    )
    @Transactional
    @Query("""
        UPDATE AccountToken t
        SET t.usedAt = :now
        WHERE t.tokenHash = :hash
          AND t.tokenType = :type
          AND t.usedAt IS NULL
          AND t.createdAt <= :now
          AND t.expiresAt > :now
        """)
    int consumeToken(
            @Param("hash") String hash,
            @Param("type") AccountTokenType type,
            @Param("now") Instant now
    );

    @Modifying(
        clearAutomatically = true,
        flushAutomatically = true
    )
    @Transactional
    @Query("""
        DELETE FROM AccountToken t
        WHERE t.user.id = :userId
          AND t.tokenType = :type
        """)
    int deleteTokensForUser(
            @Param("userId") Long userId,
            @Param("type") AccountTokenType type
    );

    @Modifying
    @Transactional
    @Query("""
        DELETE FROM AccountToken t
        WHERE t.expiresAt <= :now
        """)
    int deleteExpiredTokens(
            @Param("now") Instant now
    );
}