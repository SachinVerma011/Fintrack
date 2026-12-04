package com.expensetracker.dto.api;

import java.math.BigDecimal;
import java.util.List;

public record BudgetOverviewResponse(

    Integer month,
    Integer year,

    BigDecimal monthlySpending,

    BudgetResponse overallBudget,

    List<BudgetResponse> categoryBudgets,

    long totalBudgets,

    long safeCount,

    long warningCount,

    long limitReachedCount,

    long exceededCount,

    long alertCount

) {
}