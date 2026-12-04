
package com.expensetracker.dto;

public record FinancialInsightDto(

        String code,

        String category,

        String severity,

        String title,

        String message,

        String recommendation

) {
}
