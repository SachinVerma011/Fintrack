
package com.expensetracker.dto.api;

import com.expensetracker.entity.Expense;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseResponse(

        Long id,

        String title,

        BigDecimal amount,

        String category,

        LocalDate date,

        String paymentMethod

) {

    public static ExpenseResponse from(Expense expense) {

        return new ExpenseResponse(

                expense.getId(),

                expense.getTitle(),

                expense.getAmount(),

                expense.getCategory(),

                expense.getDate(),

                expense.getPaymentMethod()
        );
    }
}
