
package com.expensetracker.controller.api;

import com.expensetracker.dto.FinancialHealthScoreDto;
import com.expensetracker.dto.FinancialInsightDto;
import com.expensetracker.dto.FinancialInsightsDto;
import com.expensetracker.dto.MonthlyComparisonDto;
import com.expensetracker.entity.User;
import com.expensetracker.service.FinancialInsightsService;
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

import java.security.Principal;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/insights")
@Tag(
        name = "Financial Intelligence",
        description = "Financial health scoring, personalized "
                + "recommendations, spending comparisons "
                + "and intelligent financial alerts"
)
public class InsightsRestController {

    private static final Set<String> VALID_SEVERITIES =
            Set.of(
                    "CRITICAL",
                    "WARNING",
                    "SUCCESS",
                    "INFO"
            );

    private final FinancialInsightsService financialInsightsService;

    private final UserService userService;

    public InsightsRestController(
            FinancialInsightsService financialInsightsService,
            UserService userService
    ) {
        this.financialInsightsService = financialInsightsService;
        this.userService = userService;
    }

    // ==========================================
    // COMPLETE FINANCIAL INSIGHTS
    // ==========================================

    @GetMapping
    @Operation(
            summary = "Get complete financial insights",
            description = "Returns the authenticated user's "
                    + "financial overview, health score, "
                    + "monthly comparison and personalized "
                    + "recommendations for the selected period."
    )
    public ResponseEntity<FinancialInsightsDto> getInsights(

            @Parameter(
                    description = "Reporting month (1-12). "
                            + "Defaults to the current month.",
                    example = "1"
            )
            @RequestParam(required = false)
            Integer month,

            @Parameter(
                    description = "Reporting year (2000-2100). "
                            + "Defaults to the current year.",
                    example = "2098"
            )
            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        FinancialInsightsDto insights =
                loadFinancialInsights(
                        principal,
                        month,
                        year
                );

        return ResponseEntity.ok(insights);
    }

    // ==========================================
    // FINANCIAL HEALTH SCORE
    // ==========================================

    @GetMapping("/health-score")
    @Operation(
            summary = "Get financial health score",
            description = "Returns the FinTrack rule-based "
                    + "financial health score from 0 to 100, "
                    + "including the four scoring components. "
                    + "The score is null when income data "
                    + "is insufficient."
    )
    public ResponseEntity<FinancialHealthScoreDto> getHealthScore(

            @Parameter(
                    description = "Reporting month (1-12)",
                    example = "1"
            )
            @RequestParam(required = false)
            Integer month,

            @Parameter(
                    description = "Reporting year (2000-2100)",
                    example = "2098"
            )
            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        FinancialInsightsDto insights =
                loadFinancialInsights(
                        principal,
                        month,
                        year
                );

        return ResponseEntity.ok(
                insights.healthScore()
        );
    }

    // ==========================================
    // PERSONALIZED RECOMMENDATIONS
    // ==========================================

    @GetMapping("/recommendations")
    @Operation(
            summary = "Get personalized recommendations",
            description = "Returns personalized financial "
                    + "recommendations ordered by severity. "
                    + "Optionally filter by CRITICAL, WARNING, "
                    + "SUCCESS or INFO."
    )
    public ResponseEntity<List<FinancialInsightDto>> getRecommendations(

            @Parameter(
                    description = "Reporting month (1-12)",
                    example = "1"
            )
            @RequestParam(required = false)
            Integer month,

            @Parameter(
                    description = "Reporting year (2000-2100)",
                    example = "2098"
            )
            @RequestParam(required = false)
            Integer year,

            @Parameter(
                    description = "Optional severity filter: "
                            + "CRITICAL, WARNING, SUCCESS or INFO",
                    example = "WARNING"
            )
            @RequestParam(required = false)
            String severity,

            @Parameter(hidden = true)
            Principal principal
    ) {

        String normalizedSeverity =
                normalizeSeverity(severity);

        FinancialInsightsDto financialInsights =
                loadFinancialInsights(
                        principal,
                        month,
                        year
                );

        List<FinancialInsightDto> recommendations =
                financialInsights.insights();

        if (normalizedSeverity != null) {

            recommendations = recommendations.stream()

                    .filter(
                            insight ->
                                    normalizedSeverity.equals(
                                            insight.severity()
                                    )
                    )

                    .toList();
        }

        return ResponseEntity.ok(recommendations);
    }

    // ==========================================
    // MONTH-OVER-MONTH COMPARISON
    // ==========================================

    @GetMapping("/comparison")
    @Operation(
            summary = "Get monthly financial comparison",
            description = "Compares income, expenses and "
                    + "net savings with the previous month. "
                    + "Percentage changes are null when "
                    + "the previous value is zero or negative."
    )
    public ResponseEntity<MonthlyComparisonDto> getComparison(

            @Parameter(
                    description = "Reporting month (1-12)",
                    example = "1"
            )
            @RequestParam(required = false)
            Integer month,

            @Parameter(
                    description = "Reporting year (2000-2100)",
                    example = "2098"
            )
            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        FinancialInsightsDto insights =
                loadFinancialInsights(
                        principal,
                        month,
                        year
                );

        return ResponseEntity.ok(
                insights.monthlyComparison()
        );
    }

    // ==========================================
    // SMART FINANCIAL ALERTS
    // ==========================================

    @GetMapping("/alerts")
    @Operation(
            summary = "Get intelligent financial alerts",
            description = "Returns only critical and warning "
                    + "insights, including budget overspending, "
                    + "financial deficits and spending alerts."
    )
    public ResponseEntity<List<FinancialInsightDto>> getAlerts(

            @Parameter(
                    description = "Reporting month (1-12)",
                    example = "1"
            )
            @RequestParam(required = false)
            Integer month,

            @Parameter(
                    description = "Reporting year (2000-2100)",
                    example = "2098"
            )
            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        FinancialInsightsDto financialInsights =
                loadFinancialInsights(
                        principal,
                        month,
                        year
                );

        List<FinancialInsightDto> alerts =
                financialInsights.insights()

                        .stream()

                        .filter(
                                insight ->
                                        "CRITICAL".equals(
                                                insight.severity()
                                        )

                                        || "WARNING".equals(
                                                insight.severity()
                                        )
                        )

                        .toList();

        return ResponseEntity.ok(alerts);
    }

    // ==========================================
    // COMMON FINANCIAL INSIGHTS LOADER
    // ==========================================

    private FinancialInsightsDto loadFinancialInsights(
            Principal principal,
            Integer month,
            Integer year
    ) {

        User user =
                getCurrentUser(principal);

        YearMonth period =
                resolvePeriod(month, year);

        return financialInsightsService.getFinancialInsights(
                user,
                period.getMonthValue(),
                period.getYear()
        );
    }

    // ==========================================
    // AUTHENTICATED USER RESOLUTION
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

    // ==========================================
    // SEVERITY FILTER VALIDATION
    // ==========================================

    private String normalizeSeverity(
            String severity
    ) {

        if (severity == null
                || severity.isBlank()) {

            return null;
        }

        String normalized =
                severity.trim()
                        .toUpperCase(Locale.ROOT);

        if (!VALID_SEVERITIES.contains(normalized)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Severity must be CRITICAL, "
                            + "WARNING, SUCCESS or INFO"
            );
        }

        return normalized;
    }
}
