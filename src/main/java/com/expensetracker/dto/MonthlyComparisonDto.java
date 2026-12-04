
package com.expensetracker.dto;

import java.math.BigDecimal;

public record MonthlyComparisonDto(

        String currentMonth,

        String previousMonth,

        BigDecimal currentIncome,

        BigDecimal previousIncome,

        BigDecimal incomeChangePercentage,

        BigDecimal currentExpenses,

        BigDecimal previousExpenses,

        BigDecimal expenseChangePercentage,

        BigDecimal currentSavings,

        BigDecimal previousSavings,

        BigDecimal savingsChangePercentage

) {
}
