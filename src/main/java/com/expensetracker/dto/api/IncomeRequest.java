package com.expensetracker.dto.api;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record IncomeRequest(

    @NotBlank(message = "Income source is required")
    @Size(max = 150)
    @Schema(example = "Monthly Salary")
    String source,

    @NotNull(message = "Amount is required")
    @DecimalMin(
        value = "0.01",
        message = "Amount must be greater than zero"
    )
    @Digits(integer = 12, fraction = 2)
    @Schema(example = "45000.00")
    BigDecimal amount,

    @NotBlank(message = "Category is required")
    @Pattern(
        regexp = "Salary|Freelancing|Business|Investment|Rental|Gift|Other",
        message = "Invalid income category"
    )
    @Schema(example = "Salary")
    String category,

    @NotNull(message = "Date is required")
    @Schema(example = "2026-12-02")
    LocalDate date,

    @Size(
        max = 500,
        message = "Description cannot exceed 500 characters"
    )
    @Schema(example = "December monthly salary")
    String description

) {
}