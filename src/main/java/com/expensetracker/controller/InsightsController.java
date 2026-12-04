
package com.expensetracker.controller;

import com.expensetracker.dto.FinancialInsightsDto;
import com.expensetracker.entity.User;
import com.expensetracker.service.FinancialInsightsService;
import com.expensetracker.service.UserService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Month;
import java.time.YearMonth;

@Controller
@RequestMapping("/insights")
public class InsightsController {

    private final FinancialInsightsService financialInsightsService;

    private final UserService userService;

    public InsightsController(
            FinancialInsightsService financialInsightsService,
            UserService userService
    ) {
        this.financialInsightsService = financialInsightsService;
        this.userService = userService;
    }

    // ==========================================
    // SMART FINANCIAL INSIGHTS DASHBOARD
    // ==========================================

    @GetMapping
    public String showInsightsDashboard(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Principal principal,

            Model model
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        FinancialInsightsDto financialInsights =
                financialInsightsService.getFinancialInsights(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        model.addAttribute(
                "userName",
                user.getName()
        );

        model.addAttribute(
                "financialInsights",
                financialInsights
        );

        model.addAttribute(
                "healthScore",
                financialInsights.healthScore()
        );

        model.addAttribute(
                "comparison",
                financialInsights.monthlyComparison()
        );

        model.addAttribute(
                "insights",
                financialInsights.insights()
        );

        model.addAttribute(
                "selectedMonth",
                period.getMonthValue()
        );

        model.addAttribute(
                "selectedYear",
                period.getYear()
        );

        model.addAttribute(
                "monthLabel",
                financialInsights.monthLabel()
        );

        model.addAttribute(
                "months",
                Month.values()
        );

        return "insights";
    }

    // ==========================================
    // AUTHENTICATED USER
    // ==========================================

    private User getCurrentUser(
            Principal principal
    ) {

        if (principal == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required"
            );
        }

        return userService.findByEmail(
                principal.getName()
        );
    }

    // ==========================================
    // REPORTING PERIOD VALIDATION
    // ==========================================

    private YearMonth resolvePeriod(
            Integer month,
            Integer year
    ) {

        YearMonth currentPeriod =
                YearMonth.now();

        int selectedMonth = month == null

                ? currentPeriod.getMonthValue()

                : month;

        int selectedYear = year == null

                ? currentPeriod.getYear()

                : year;

        if (selectedMonth < 1
                || selectedMonth > 12) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Month must be between 1 and 12"
            );
        }

        if (selectedYear < 2000
                || selectedYear > 2100) {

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
