package com.expensetracker.dto.api;

import java.math.BigDecimal;

import com.expensetracker.dto.BudgetSummaryDto;

public record BudgetResponse(

    Long id,
    String category,
    BigDecimal budgetAmount,
    BigDecimal spentAmount,
    BigDecimal remainingAmount,
    BigDecimal utilization,
    BigDecimal progressPercentage,
    String status,
    Integer month,
    Integer year

) {

    public static BudgetResponse from(
            BudgetSummaryDto budget
    ) {

        return new BudgetResponse(
            budget.id(),
            budget.category(),
            budget.budgetAmount(),
            budget.spentAmount(),
            budget.remainingAmount(),
            budget.utilization(),
            budget.progressPercentage(),
            budget.status(),
            budget.month(),
            budget.year()
        );
    }
}