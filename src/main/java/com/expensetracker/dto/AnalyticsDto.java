
package com.expensetracker.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record AnalyticsDto(

        BigDecimal totalIncome,

        BigDecimal totalExpenses,

        BigDecimal netSavings,

        BigDecimal savingsRate,

        BigDecimal averageDailySpending,

        long expenseCount,

        long incomeCount,

        String highestSpendingCategory,

        BigDecimal highestCategoryAmount,

        String financialStatus,

        Map<String, BigDecimal> categoryExpenses,

        Map<String, BigDecimal> incomeSources,

        List<MonthlyTrendDto> monthlyTrends

) {
}
