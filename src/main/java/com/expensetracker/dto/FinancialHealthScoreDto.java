
package com.expensetracker.dto;

public record FinancialHealthScoreDto(

        Integer score,

        String status,

        int savingsScore,

        int expenseScore,

        int budgetScore,

        int trendScore,

        String description

) {
}
