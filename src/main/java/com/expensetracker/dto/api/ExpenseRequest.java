
package com.expensetracker.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(

        @NotBlank(message = "Title is required")
        @Size(max = 150)

        @Schema(example = "College Books")

        String title,

        @NotNull(message = "Amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Amount must be positive"
        )
        @Digits(integer = 12, fraction = 2)

        @Schema(example = "1500.00")

        BigDecimal amount,

        @NotBlank(message = "Category is required")
        @Pattern(
                regexp = "Food|Travel|Shopping|Education|Health|Bills|Entertainment|Other",
                message = "Invalid expense category"
        )

        @Schema(example = "Education")

        String category,

        @NotNull(message = "Date is required")

        @Schema(example = "2026-12-02")

        LocalDate date,

        @NotBlank(message = "Payment method is required")
        @Pattern(
                regexp = "Cash|UPI|Debit Card|Credit Card|Net Banking",
                message = "Invalid payment method"
        )

        @Schema(example = "UPI")

        String paymentMethod

) {
}
