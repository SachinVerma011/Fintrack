package com.expensetracker.dto.api;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.expensetracker.entity.Income;

public record IncomeResponse(

    Long id,
    String source,
    BigDecimal amount,
    String category,
    LocalDate date,
    String description

) {

    public static IncomeResponse from(Income income) {

        return new IncomeResponse(
            income.getId(),
            income.getSource(),
            income.getAmount(),
            income.getCategory(),
            income.getDate(),
            income.getDescription()
        );
    }
}