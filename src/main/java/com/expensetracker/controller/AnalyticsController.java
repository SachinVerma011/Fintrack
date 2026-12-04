
package com.expensetracker.controller;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;

import com.expensetracker.entity.User;

import com.expensetracker.service.AnalyticsService;
import com.expensetracker.service.BudgetService;
import com.expensetracker.service.UserService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final UserService userService;
    private final BudgetService budgetService;

    public AnalyticsController(

            AnalyticsService analyticsService,

            UserService userService,

            BudgetService budgetService) {

        this.analyticsService = analyticsService;
        this.userService = userService;
        this.budgetService = budgetService;
    }

    // Get currently authenticated user

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName());
    }

    // Analytics dashboard

    @GetMapping
    public String analyticsPage(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Model model,

            Principal principal) {

        User user = getCurrentUser(principal);

        YearMonth current =
                YearMonth.now();

        int selectedMonth = month == null
                ? current.getMonthValue()
                : month;

        int selectedYear = year == null
                ? current.getYear()
                : year;

        // Validate month and year

        if (selectedMonth < 1
                || selectedMonth > 12
                || selectedYear < 2000
                || selectedYear > 2100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid month or year"
            );
        }

        YearMonth selectedPeriod =
                YearMonth.of(
                        selectedYear,
                        selectedMonth
                );

        // Generate financial analytics

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                        user,
                        selectedMonth,
                        selectedYear
                );

        // Get selected month's budget analytics

        List<BudgetSummaryDto> budgetSummaries =
                budgetService.getBudgetSummaries(
                        user,
                        selectedMonth,
                        selectedYear
                );

        BudgetSummaryDto overallBudget =
                budgetSummaries.stream()
                        .filter(b ->
                            "Overall".equals(b.category()))
                        .findFirst()
                        .orElse(null);

        List<BudgetSummaryDto> categoryBudgets =
                budgetSummaries.stream()
                        .filter(b ->
                            !"Overall".equals(b.category()))
                        .toList();

        // Add analytics data to frontend

        model.addAttribute(
                "userName",
                user.getName());

        model.addAttribute(
                "analytics",
                analytics);

        model.addAttribute(
                "overallBudget",
                overallBudget);

        model.addAttribute(
                "categoryBudgets",
                categoryBudgets);

        model.addAttribute(
                "selectedMonth",
                selectedMonth);

        model.addAttribute(
                "selectedYear",
                selectedYear);

        model.addAttribute(
                "monthLabel",
                selectedPeriod.format(
                        DateTimeFormatter.ofPattern(
                                "MMMM yyyy",
                                Locale.ENGLISH
                        )
                ));

        // Prepare chart data

        model.addAttribute(
                "trendLabels",
                analytics.monthlyTrends()
                        .stream()
                        .map(t -> t.month())
                        .toList());

        model.addAttribute(
                "incomeTrend",
                analytics.monthlyTrends()
                        .stream()
                        .map(t -> t.income())
                        .toList());

        model.addAttribute(
                "expenseTrend",
                analytics.monthlyTrends()
                        .stream()
                        .map(t -> t.expenses())
                        .toList());

        model.addAttribute(
                "savingsTrend",
                analytics.monthlyTrends()
                        .stream()
                        .map(t -> t.savings())
                        .toList());

        model.addAttribute(
                "expenseLabels",
                analytics.categoryExpenses()
                        .keySet());

        model.addAttribute(
                "expenseValues",
                analytics.categoryExpenses()
                        .values());

        model.addAttribute(
                "incomeLabels",
                analytics.incomeSources()
                        .keySet());

        model.addAttribute(
                "incomeValues",
                analytics.incomeSources()
                        .values());

        return "analytics";
    }
}
