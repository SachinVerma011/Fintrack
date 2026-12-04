package com.expensetracker.controller.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.YearMonth;
import java.util.List;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;

import com.expensetracker.dto.api.BudgetResponse;
import com.expensetracker.dto.api.FinancialSummaryResponse;

import com.expensetracker.entity.User;

import com.expensetracker.service.AnalyticsService;
import com.expensetracker.service.BudgetService;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.IncomeService;
import com.expensetracker.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/summary")
@Tag(
    name = "Financial Summary",
    description = "Complete financial overview of the authenticated user"
)
public class FinancialSummaryRestController {

    private final UserService userService;

    private final ExpenseService expenseService;

    private final IncomeService incomeService;

    private final AnalyticsService analyticsService;

    private final BudgetService budgetService;

    public FinancialSummaryRestController(

            UserService userService,

            ExpenseService expenseService,

            IncomeService incomeService,

            AnalyticsService analyticsService,

            BudgetService budgetService
    ) {

        this.userService = userService;

        this.expenseService = expenseService;

        this.incomeService = incomeService;

        this.analyticsService = analyticsService;

        this.budgetService = budgetService;
    }

    // GET COMPLETE FINANCIAL SUMMARY

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(
        summary = "Get complete financial summary",
        description = "Returns lifetime financial totals together with analytics and budgets for the selected month"
    )
    public ResponseEntity<FinancialSummaryResponse>
            getFinancialSummary(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = userService.findByEmail(
                principal.getName()
        );

        YearMonth period = resolvePeriod(month, year);

        // LIFETIME FINANCIAL TOTALS

        BigDecimal totalIncome =
                incomeService.getTotalIncome(user);

        BigDecimal totalExpenses =
                expenseService.getTotalExpenses(user);

        BigDecimal netSavings =
                totalIncome.subtract(totalExpenses);

        BigDecimal savingsRate =
                calculateSavingsRate(
                    totalIncome,
                    netSavings
                );

        // TRANSACTION COUNTS

        long incomeCount =
                incomeService.getIncomeCount(user);

        long expenseCount =
                expenseService.getExpenseCount(user);

        long totalTransactions =
                incomeCount + expenseCount;

        // MONTHLY ANALYTICS

        AnalyticsDto monthlyAnalytics =
                analyticsService.getAnalytics(
                    user,
                    period.getMonthValue(),
                    period.getYear()
                );

        // MONTHLY BUDGET INFORMATION

        List<BudgetSummaryDto> budgets =
                budgetService.getBudgetSummaries(
                    user,
                    period.getMonthValue(),
                    period.getYear()
                );

        BudgetResponse overallBudget =
                budgets.stream()
                    .filter(budget ->
                        "Overall".equals(
                            budget.category()
                        )
                    )
                    .findFirst()
                    .map(BudgetResponse::from)
                    .orElse(null);

        long budgetAlertCount =
                budgets.stream()
                    .filter(budget ->
                        "WARNING".equals(budget.status())
                        || "LIMIT_REACHED".equals(budget.status())
                        || "EXCEEDED".equals(budget.status())
                    )
                    .count();

        // BUILD COMPLETE RESPONSE

        FinancialSummaryResponse response =
                new FinancialSummaryResponse(

                    user.getName(),

                    totalIncome,

                    totalExpenses,

                    netSavings,

                    savingsRate,

                    incomeCount,

                    expenseCount,

                    totalTransactions,

                    period.getMonthValue(),

                    period.getYear(),

                    monthlyAnalytics,

                    overallBudget,

                    budgetAlertCount,

                    monthlyAnalytics.categoryExpenses()
                );

        return ResponseEntity.ok(response);
    }

    // CALCULATE SAVINGS RATE

    private BigDecimal calculateSavingsRate(

            BigDecimal totalIncome,

            BigDecimal netSavings
    ) {

        if (totalIncome.signum() <= 0) {

            return BigDecimal.ZERO;
        }

        return netSavings
                .multiply(BigDecimal.valueOf(100))
                .divide(
                    totalIncome,
                    2,
                    RoundingMode.HALF_UP
                );
    }

    // VALIDATE MONTH AND YEAR

    private YearMonth resolvePeriod(

            Integer month,

            Integer year
    ) {

        YearMonth current = YearMonth.now();

        int selectedMonth =
                month == null
                    ? current.getMonthValue()
                    : month;

        int selectedYear =
                year == null
                    ? current.getYear()
                    : year;

        if (selectedMonth < 1 || selectedMonth > 12) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Month must be between 1 and 12"
            );
        }

        if (selectedYear < 2000 || selectedYear > 2100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Year must be between 2000 and 2100"
            );
        }

        return YearMonth.of(
                selectedYear,
                selectedMonth
        );
    }
}