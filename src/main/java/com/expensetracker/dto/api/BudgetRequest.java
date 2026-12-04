package com.expensetracker.dto.api;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record BudgetRequest(

    @NotBlank(message = "Budget category is required")
    @Pattern(
        regexp = "Overall|Food|Travel|Shopping|Education|Health|Bills|Entertainment|Other",
        message = "Invalid budget category"
    )
    @Schema(example = "Food")
    String category,

    @NotNull(message = "Budget amount is required")
    @DecimalMin(
        value = "0.01",
        message = "Budget amount must be greater than zero"
    )
    @Digits(integer = 12, fraction = 2)
    @Schema(example = "5000.00")
    BigDecimal amount,

    @NotNull(message = "Month is required")
    @Min(value = 1, message = "Month must be between 1 and 12")
    @Max(value = 12, message = "Month must be between 1 and 12")
    @Schema(example = "12")
    Integer month,

    @NotNull(message = "Year is required")
    @Min(value = 2000, message = "Year must be at least 2000")
    @Max(value = 2100, message = "Year cannot exceed 2100")
    @Schema(example = "2026")
    Integer year

) {
}