
package com.expensetracker.service;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.MonthlyTrendDto;

import com.expensetracker.entity.User;

import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;

    public AnalyticsService(
            ExpenseRepository expenseRepository,
            IncomeRepository incomeRepository) {

        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
    }

    // Convert null database results to zero

    private BigDecimal safeAmount(BigDecimal amount) {

        return amount == null
                ? BigDecimal.ZERO
                : amount;
    }

    // Calculate monthly income

    public BigDecimal getMonthlyIncome(
            User user,
            YearMonth period) {

        return safeAmount(
                incomeRepository.calculateMonthlyIncome(
                        user.getId(),
                        period.atDay(1),
                        period.atEndOfMonth()
                )
        );
    }

    // Calculate monthly expenses

    public BigDecimal getMonthlyExpenses(
            User user,
            YearMonth period) {

        return safeAmount(
                expenseRepository.calculateMonthlyExpenses(
                        user.getId(),
                        period.atDay(1),
                        period.atEndOfMonth()
                )
        );
    }

    // Calculate savings rate

    private BigDecimal calculateSavingsRate(
            BigDecimal income,
            BigDecimal savings) {

        if (income.signum() == 0) {

            return BigDecimal.ZERO;
        }

        return savings
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        income,
                        2,
                        RoundingMode.HALF_UP
                );
    }

    // Convert JPQL result into category map

    private Map<String, BigDecimal> convertToMap(
            List<Object[]> results) {

        Map<String, BigDecimal> data =
                new LinkedHashMap<>();

        for (Object[] row : results) {

            String category = (String) row[0];

            BigDecimal amount =
                    safeAmount((BigDecimal) row[1]);

            data.put(category, amount);
        }

        return data;
    }

    // Category-wise monthly expenses

    public Map<String, BigDecimal> getExpenseBreakdown(
            User user,
            YearMonth period) {

        return convertToMap(
                expenseRepository
                .getCategoryWiseMonthlyExpenses(
                        user.getId(),
                        period.atDay(1),
                        period.atEndOfMonth()
                )
        );
    }

    // Income breakdown by source category

    public Map<String, BigDecimal> getIncomeBreakdown(
            User user,
            YearMonth period) {

        return convertToMap(
                incomeRepository
                .getCategoryWiseMonthlyIncome(
                        user.getId(),
                        period.atDay(1),
                        period.atEndOfMonth()
                )
        );
    }

    // Last six months financial trends

    public List<MonthlyTrendDto> getMonthlyTrends(
            User user,
            YearMonth selectedMonth) {

        List<MonthlyTrendDto> trends =
                new ArrayList<>();

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "MMM yyyy",
                        Locale.ENGLISH
                );

        for (int i = 5; i >= 0; i--) {

            YearMonth period =
                    selectedMonth.minusMonths(i);

            BigDecimal income =
                    getMonthlyIncome(user, period);

            BigDecimal expenses =
                    getMonthlyExpenses(user, period);

            BigDecimal savings =
                    income.subtract(expenses);

            trends.add(
                    new MonthlyTrendDto(
                            period.format(formatter),
                            income,
                            expenses,
                            savings
                    )
            );
        }

        return trends;
    }

    // Rule-based monthly cash flow status

    private String calculateFinancialStatus(
            BigDecimal income,
            BigDecimal expenses,
            BigDecimal savingsRate) {

        if (income.signum() == 0
                && expenses.signum() == 0) {

            return "NO_DATA";
        }

        if (income.signum() == 0) {

            return "NO_INCOME";
        }

        if (expenses.compareTo(income) > 0) {

            return "DEFICIT";
        }

        if (savingsRate.compareTo(
                BigDecimal.valueOf(20)) >= 0) {

            return "HEALTHY";
        }

        if (savingsRate.compareTo(
                BigDecimal.valueOf(10)) >= 0) {

            return "MODERATE";
        }

        return "NEEDS_ATTENTION";
    }

    // Generate complete analytics report

    public AnalyticsDto getAnalytics(
            User user,
            int month,
            int year) {

        YearMonth period =
                YearMonth.of(year, month);

        LocalDate startDate =
                period.atDay(1);

        LocalDate endDate =
                period.atEndOfMonth();

        BigDecimal totalIncome =
                getMonthlyIncome(user, period);

        BigDecimal totalExpenses =
                getMonthlyExpenses(user, period);

        BigDecimal netSavings =
                totalIncome.subtract(totalExpenses);

        BigDecimal savingsRate =
                calculateSavingsRate(
                        totalIncome,
                        netSavings
                );

        // Average per calendar day of selected month

        BigDecimal averageDailySpending =
                totalExpenses.divide(
                        BigDecimal.valueOf(
                                period.lengthOfMonth()
                        ),
                        2,
                        RoundingMode.HALF_UP
                );

        long expenseCount =
                expenseRepository
                .countByUserIdAndDateBetween(
                        user.getId(),
                        startDate,
                        endDate
                );

        long incomeCount =
                incomeRepository
                .countByUserIdAndDateBetween(
                        user.getId(),
                        startDate,
                        endDate
                );

        Map<String, BigDecimal> categoryExpenses =
                getExpenseBreakdown(user, period);

        Map<String, BigDecimal> incomeSources =
                getIncomeBreakdown(user, period);

        // Find highest spending category

        Map.Entry<String, BigDecimal> highestCategory =
                categoryExpenses.entrySet()
                        .stream()
                        .max(Map.Entry.comparingByValue())
                        .orElse(null);

        String highestSpendingCategory =
                highestCategory == null
                        ? "No Data"
                        : highestCategory.getKey();

        BigDecimal highestCategoryAmount =
                highestCategory == null
                        ? BigDecimal.ZERO
                        : highestCategory.getValue();

        String financialStatus =
                calculateFinancialStatus(
                        totalIncome,
                        totalExpenses,
                        savingsRate
                );

        List<MonthlyTrendDto> monthlyTrends =
                getMonthlyTrends(user, period);

        return new AnalyticsDto(

                totalIncome,

                totalExpenses,

                netSavings,

                savingsRate,

                averageDailySpending,

                expenseCount,

                incomeCount,

                highestSpendingCategory,

                highestCategoryAmount,

                financialStatus,

                categoryExpenses,

                incomeSources,

                monthlyTrends
        );
    }
}
