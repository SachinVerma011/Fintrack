package com.expensetracker.controller.api;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.MonthlyTrendDto;

import com.expensetracker.entity.User;

import com.expensetracker.service.AnalyticsService;
import com.expensetracker.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(
    name = "Financial Analytics",
    description = "REST APIs for financial analytics, spending patterns and monthly trends"
)
public class AnalyticsRestController {

    private final AnalyticsService analyticsService;

    private final UserService userService;

    public AnalyticsRestController(
            AnalyticsService analyticsService,
            UserService userService
    ) {

        this.analyticsService = analyticsService;
        this.userService = userService;
    }

    // GET COMPLETE MONTHLY ANALYTICS

    @GetMapping
    @Operation(
        summary = "Get monthly financial analytics",
        description = "Returns complete financial analytics for the selected month and year"
    )
    public ResponseEntity<AnalyticsDto> getAnalytics(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                    user,
                    period.getMonthValue(),
                    period.getYear()
                );

        return ResponseEntity.ok(analytics);
    }

    // GET SIX-MONTH FINANCIAL TRENDS

    @GetMapping("/trends")
    @Operation(
        summary = "Get six-month financial trends",
        description = "Returns monthly income, expenses and savings for six months ending in the selected month"
    )
    public ResponseEntity<List<MonthlyTrendDto>> getTrends(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                    user,
                    period.getMonthValue(),
                    period.getYear()
                );

        return ResponseEntity.ok(
                analytics.monthlyTrends()
        );
    }

    // GET CATEGORY-WISE EXPENSES

    @GetMapping("/expenses")
    @Operation(
        summary = "Get category-wise expenses",
        description = "Returns monthly spending grouped by expense category"
    )
    public ResponseEntity<Map<String, BigDecimal>>
            getExpenseBreakdown(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                    user,
                    period.getMonthValue(),
                    period.getYear()
                );

        return ResponseEntity.ok(
                analytics.categoryExpenses()
        );
    }

    // GET CATEGORY-WISE INCOME

    @GetMapping("/incomes")
    @Operation(
        summary = "Get category-wise income",
        description = "Returns monthly income grouped by income category"
    )
    public ResponseEntity<Map<String, BigDecimal>>
            getIncomeBreakdown(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                    user,
                    period.getMonthValue(),
                    period.getYear()
                );

        return ResponseEntity.ok(
                analytics.incomeSources()
        );
    }

    // GET AUTHENTICATED USER

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName()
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