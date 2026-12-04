
package com.expensetracker.dto;

import java.math.BigDecimal;
import java.util.List;

public record FinancialInsightsDto(

        String userName,

        Integer month,

        Integer year,

        String monthLabel,

        BigDecimal totalIncome,

        BigDecimal totalExpenses,

        BigDecimal netSavings,

        BigDecimal savingsRate,

        String highestSpendingCategory,

        BigDecimal highestCategoryAmount,

        FinancialHealthScoreDto healthScore,

        MonthlyComparisonDto monthlyComparison,

        List<FinancialInsightDto> insights,

        long totalInsights,

        long positiveInsights,

        long informationalInsights,

        long warningInsights,

        long criticalInsights

) {
}
