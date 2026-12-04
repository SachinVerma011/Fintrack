package com.expensetracker.dto.api;

import java.math.BigDecimal;
import java.util.Map;

import com.expensetracker.dto.AnalyticsDto;

public record FinancialSummaryResponse(

    String userName,

    BigDecimal totalIncome,

    BigDecimal totalExpenses,

    BigDecimal netSavings,

    BigDecimal savingsRate,

    long incomeCount,

    long expenseCount,

    long totalTransactions,

    Integer month,

    Integer year,

    AnalyticsDto monthlyAnalytics,

    BudgetResponse overallBudget,

    long budgetAlertCount,

    Map<String, BigDecimal> categoryExpenses

) {
}