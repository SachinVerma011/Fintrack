
package com.expensetracker.repository;

import com.expensetracker.entity.Income;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface IncomeRepository
        extends JpaRepository<Income, Long> {

    // Existing methods

    List<Income> findByUserIdOrderByDateDescIdDesc(
            Long userId);

    Optional<Income> findByIdAndUserId(
            Long id, Long userId);

    long countByUserId(Long userId);

    // All-time income

    @Query("""
            SELECT SUM(i.amount)
            FROM Income i
            WHERE i.user.id = :userId
            """)
    BigDecimal calculateTotalIncome(
            @Param("userId") Long userId
    );

    // Monthly income

    @Query("""
            SELECT SUM(i.amount)
            FROM Income i
            WHERE i.user.id = :userId
            AND i.date BETWEEN :startDate AND :endDate
            """)
    BigDecimal calculateMonthlyIncome(

            @Param("userId") Long userId,

            @Param("startDate") LocalDate startDate,

            @Param("endDate") LocalDate endDate
    );

    // Monthly income transaction count

    long countByUserIdAndDateBetween(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    // Income source aggregation by category

    @Query("""
            SELECT i.category, SUM(i.amount)
            FROM Income i
            WHERE i.user.id = :userId
            AND i.date BETWEEN :startDate AND :endDate
            GROUP BY i.category
            ORDER BY SUM(i.amount) DESC
            """)
    List<Object[]> getCategoryWiseMonthlyIncome(

            @Param("userId") Long userId,

            @Param("startDate") LocalDate startDate,

            @Param("endDate") LocalDate endDate
    );
}
