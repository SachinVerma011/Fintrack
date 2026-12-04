
package com.expensetracker.repository;

import com.expensetracker.entity.Expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository
        extends JpaRepository<Expense, Long>,
                JpaSpecificationExecutor<Expense> {

    List<Expense> findByUserIdOrderByDateDescIdDesc(
            Long userId
    );

    Optional<Expense> findByIdAndUserId(
            Long id,
            Long userId
    );

    long countByUserId(Long userId);

    // Monthly Expense Calculation

    @Query("""
            SELECT SUM(e.amount)
            FROM Expense e
            WHERE e.user.id = :userId
            AND e.date BETWEEN :startDate AND :endDate
            """)
    BigDecimal calculateMonthlyExpenses(

            @Param("userId") Long userId,

            @Param("startDate") LocalDate startDate,

            @Param("endDate") LocalDate endDate
    );

    // Category-wise Monthly Expense Calculation

    @Query("""
            SELECT SUM(e.amount)
            FROM Expense e
            WHERE e.user.id = :userId
            AND e.category = :category
            AND e.date BETWEEN :startDate AND :endDate
            """)
    BigDecimal calculateCategoryMonthlyExpenses(

            @Param("userId") Long userId,

            @Param("category") String category,

            @Param("startDate") LocalDate startDate,

            @Param("endDate") LocalDate endDate
    );

    // Monthly Expense Count

    long countByUserIdAndDateBetween(

            Long userId,

            LocalDate startDate,

            LocalDate endDate
    );

    // Analytics Category Breakdown

    @Query("""
            SELECT e.category, SUM(e.amount)
            FROM Expense e
            WHERE e.user.id = :userId
            AND e.date BETWEEN :startDate AND :endDate
            GROUP BY e.category
            ORDER BY SUM(e.amount) DESC
            """)
    List<Object[]> getCategoryWiseMonthlyExpenses(

            @Param("userId") Long userId,

            @Param("startDate") LocalDate startDate,

            @Param("endDate") LocalDate endDate
    );
}
