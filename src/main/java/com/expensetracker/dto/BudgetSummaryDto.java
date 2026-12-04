
package com.expensetracker.dto;

import java.math.BigDecimal;

public record BudgetSummaryDto(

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
}
