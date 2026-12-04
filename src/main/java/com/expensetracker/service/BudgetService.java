
package com.expensetracker.service;

import com.expensetracker.dto.BudgetDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.Budget;
import com.expensetracker.entity.User;
import com.expensetracker.repository.BudgetRepository;
import com.expensetracker.repository.ExpenseRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ExpenseRepository expenseRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            ExpenseRepository expenseRepository) {

        this.budgetRepository = budgetRepository;
        this.expenseRepository = expenseRepository;
    }

    // Get budget with ownership verification

    public Budget getBudgetById(Long id, User user) {

        return budgetRepository
                .findByIdAndUserId(id, user.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Budget not found"));
    }

    // Add or update budget

    @Transactional
    public Budget saveBudget(BudgetDto dto, User user) {

        Budget budget;

        if (dto.getId() != null) {

            budget = getBudgetById(
                    dto.getId(), user);

        } else {

            budget = new Budget();
        }

        Optional<Budget> existingBudget =
                budgetRepository
                .findByUserIdAndCategoryAndMonthAndYear(
                        user.getId(),
                        dto.getCategory(),
                        dto.getMonth(),
                        dto.getYear()
                );

        if (existingBudget.isPresent()
                && !existingBudget.get()
                    .getId().equals(dto.getId())) {

            throw new IllegalArgumentException(
                    "Budget already exists for this category and month.");
        }

        budget.setCategory(dto.getCategory());
        budget.setAmount(dto.getAmount());
        budget.setMonth(dto.getMonth());
        budget.setYear(dto.getYear());
        budget.setUser(user);

        return budgetRepository.saveAndFlush(budget);
    }

    // Convert entity into form DTO

    public BudgetDto getBudgetDto(Long id, User user) {

        Budget budget = getBudgetById(id, user);

        BudgetDto dto = new BudgetDto();

        dto.setId(budget.getId());
        dto.setCategory(budget.getCategory());
        dto.setAmount(budget.getAmount());
        dto.setMonth(budget.getMonth());
        dto.setYear(budget.getYear());

        return dto;
    }

    // Delete budget securely

    @Transactional
    public void deleteBudget(Long id, User user) {

        Budget budget = getBudgetById(id, user);

        budgetRepository.delete(budget);
    }

    // Calculate overall monthly spending

    public BigDecimal getMonthlySpending(
            User user, int month, int year) {

        YearMonth selectedMonth =
                YearMonth.of(year, month);

        LocalDate startDate =
                selectedMonth.atDay(1);

        LocalDate endDate =
                selectedMonth.atEndOfMonth();

        BigDecimal total =
                expenseRepository.calculateMonthlyExpenses(
                        user.getId(),
                        startDate,
                        endDate
                );

        return total == null
                ? BigDecimal.ZERO
                : total;
    }

    // Calculate category-specific spending

    public BigDecimal getCategorySpending(
            User user,
            String category,
            int month,
            int year) {

        YearMonth selectedMonth =
                YearMonth.of(year, month);

        BigDecimal total =
                expenseRepository
                .calculateCategoryMonthlyExpenses(
                        user.getId(),
                        category,
                        selectedMonth.atDay(1),
                        selectedMonth.atEndOfMonth()
                );

        return total == null
                ? BigDecimal.ZERO
                : total;
    }

    // Generate monthly budget summaries

    @Transactional(readOnly = true)
    public List<BudgetSummaryDto> getBudgetSummaries(
            User user, int month, int year) {

        return budgetRepository
                .findByUserIdAndMonthAndYearOrderByCategoryAsc(
                        user.getId(),
                        month,
                        year
                )
                .stream()
                .map(budget -> createSummary(budget, user))
                .toList();
    }

    // Calculate budget utilization and alert status

    private BudgetSummaryDto createSummary(
            Budget budget, User user) {

        BigDecimal spent;

        if ("Overall".equals(budget.getCategory())) {

            spent = getMonthlySpending(
                    user,
                    budget.getMonth(),
                    budget.getYear()
            );

        } else {

            spent = getCategorySpending(
                    user,
                    budget.getCategory(),
                    budget.getMonth(),
                    budget.getYear()
            );
        }

        BigDecimal remaining =
                budget.getAmount().subtract(spent);

        BigDecimal utilization =
                spent.multiply(BigDecimal.valueOf(100))
                        .divide(
                                budget.getAmount(),
                                2,
                                RoundingMode.HALF_UP
                        );

        BigDecimal progressPercentage =
                utilization.min(BigDecimal.valueOf(100))
                           .max(BigDecimal.ZERO);

        String status;

        int comparison =
                spent.compareTo(budget.getAmount());

        if (comparison > 0) {

            status = "EXCEEDED";

        } else if (comparison == 0) {

            status = "LIMIT_REACHED";

        } else if (
                spent.compareTo(
                    budget.getAmount()
                          .multiply(new BigDecimal("0.80"))
                ) >= 0) {

            status = "WARNING";

        } else {

            status = "SAFE";
        }

        return new BudgetSummaryDto(

                budget.getId(),

                budget.getCategory(),

                budget.getAmount(),

                spent,

                remaining,

                utilization,

                progressPercentage,

                status,

                budget.getMonth(),

                budget.getYear()
        );
    }
}
