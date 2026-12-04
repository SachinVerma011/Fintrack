package com.expensetracker.dto;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import com.expensetracker.dto.api.ExpenseResponse;
import com.expensetracker.dto.api.IncomeResponse;

public record FinancialReportDto(

    String userName,

    YearMonth reportingPeriod,

    LocalDateTime generatedAt,

    AnalyticsDto analytics,

    List<ExpenseResponse> expenses,

    List<IncomeResponse> incomes,

    List<BudgetSummaryDto> budgets

) {
}