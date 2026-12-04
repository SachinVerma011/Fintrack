
package com.expensetracker.controller.api;

import com.expensetracker.dto.FinancialHealthScoreDto;
import com.expensetracker.dto.FinancialInsightDto;
import com.expensetracker.dto.FinancialInsightsDto;
import com.expensetracker.dto.MonthlyComparisonDto;
import com.expensetracker.entity.User;
import com.expensetracker.exception.GlobalApiExceptionHandler;
import com.expensetracker.service.FinancialInsightsService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Insights REST Controller Tests")
class InsightsRestControllerTest {

    private static final String BASE_URL =
            "/api/v1/insights";

    private static final String EMAIL =
            "insights-api@fintrack.example";

    private static final int MONTH = 1;

    private static final int YEAR = 2098;

    @Mock
    private FinancialInsightsService financialInsightsService;

    @Mock
    private UserService userService;

    @InjectMocks
    private InsightsRestController insightsRestController;

    private MockMvc mockMvc;

    private User user;

    private User anotherUser;

    private Principal principal;

    private FinancialInsightsDto financialInsights;

    private FinancialHealthScoreDto healthScore;

    private MonthlyComparisonDto monthlyComparison;

    private FinancialInsightDto criticalInsight;

    private FinancialInsightDto warningInsight;

    private FinancialInsightDto successInsight;

    private FinancialInsightDto infoInsight;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(insightsRestController)
                .setControllerAdvice(
                        new GlobalApiExceptionHandler()
                )
                .build();

        user = createUser(
                1L,
                "FinTrack Test User",
                EMAIL
        );

        anotherUser = createUser(
                2L,
                "Another User",
                "another@fintrack.example"
        );

        principal = () -> EMAIL;

        healthScore = new FinancialHealthScoreDto(
                82,
                "EXCELLENT",
                35,
                20,
                15,
                12,
                "Your financial indicators are performing well."
        );

        monthlyComparison = new MonthlyComparisonDto(
                "January 2098",
                "December 2097",
                money("50000.00"),
                money("40000.00"),
                money("25.00"),
                money("35000.00"),
                money("35000.00"),
                money("0.00"),
                money("15000.00"),
                money("5000.00"),
                money("200.00")
        );

        criticalInsight = new FinancialInsightDto(
                "BUDGET_EXCEEDED_1",
                "BUDGET",
                "CRITICAL",
                "Food Budget Exceeded",
                "Your food budget has been exceeded.",
                "Review unnecessary spending."
        );

        warningInsight = new FinancialInsightDto(
                "BUDGET_WARNING_2",
                "BUDGET",
                "WARNING",
                "Shopping Budget Alert",
                "Your shopping budget is near its limit.",
                "Monitor remaining spending."
        );

        successInsight = new FinancialInsightDto(
                "HEALTHY_SAVINGS",
                "SAVINGS",
                "SUCCESS",
                "Healthy Savings Rate",
                "Your savings rate is healthy.",
                "Maintain your savings routine."
        );

        infoInsight = new FinancialInsightDto(
                "TOP_SPENDING_CATEGORY",
                "SPENDING",
                "INFO",
                "Highest Spending Category",
                "Food is your largest spending category.",
                "Monitor category spending."
        );

        financialInsights = createFinancialInsights(
                MONTH,
                YEAR,
                healthScore,
                monthlyComparison,
                List.of(
                        criticalInsight,
                        warningInsight,
                        successInsight,
                        infoInsight
                )
        );
    }

    // ==========================================
    // COMPLETE FINANCIAL INSIGHTS
    // ==========================================

    @Test
    @DisplayName("TC-01: Get complete financial insights")
    void shouldReturnCompleteFinancialInsights()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest(""))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.userName")
                        .value("FinTrack Test User"))
                .andExpect(jsonPath("$.month").value(MONTH))
                .andExpect(jsonPath("$.year").value(YEAR))
                .andExpect(jsonPath("$.monthLabel")
                        .value("January 2098"));

        verify(userService).findByEmail(EMAIL);

        verify(financialInsightsService)
                .getFinancialInsights(user, MONTH, YEAR);
    }

    @Test
    @DisplayName("TC-02: Verify complete JSON response structure")
    void shouldReturnExpectedJsonStructure()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest(""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userName").exists())
                .andExpect(jsonPath("$.month").exists())
                .andExpect(jsonPath("$.year").exists())
                .andExpect(jsonPath("$.monthLabel").exists())
                .andExpect(jsonPath("$.totalIncome").isNumber())
                .andExpect(jsonPath("$.totalExpenses").isNumber())
                .andExpect(jsonPath("$.netSavings").isNumber())
                .andExpect(jsonPath("$.savingsRate").isNumber())
                .andExpect(jsonPath("$.highestSpendingCategory")
                        .exists())
                .andExpect(jsonPath("$.highestCategoryAmount")
                        .isNumber())
                .andExpect(jsonPath("$.healthScore").isMap())
                .andExpect(jsonPath("$.monthlyComparison").isMap())
                .andExpect(jsonPath("$.insights").isArray())
                .andExpect(jsonPath("$.totalInsights").isNumber())
                .andExpect(jsonPath("$.positiveInsights").isNumber())
                .andExpect(jsonPath("$.informationalInsights")
                        .isNumber())
                .andExpect(jsonPath("$.warningInsights").isNumber())
                .andExpect(jsonPath("$.criticalInsights").isNumber())
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.email")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.role")
                        .doesNotHaveJsonPath());
    }

    @Test
    @DisplayName("TC-03: Verify financial totals and savings rate")
    void shouldReturnCorrectFinancialTotals()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest(""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome")
                        .value(50000.0))
                .andExpect(jsonPath("$.totalExpenses")
                        .value(35000.0))
                .andExpect(jsonPath("$.netSavings")
                        .value(15000.0))
                .andExpect(jsonPath("$.savingsRate")
                        .value(30.0))
                .andExpect(jsonPath("$.highestSpendingCategory")
                        .value("Food"))
                .andExpect(jsonPath("$.highestCategoryAmount")
                        .value(12000.0));
    }

    @Test
    @DisplayName("TC-04: Verify insight severity counts and ordering")
    void shouldReturnCorrectInsightCounts()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest(""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInsights").value(4))
                .andExpect(jsonPath("$.positiveInsights").value(1))
                .andExpect(jsonPath("$.informationalInsights")
                        .value(1))
                .andExpect(jsonPath("$.warningInsights").value(1))
                .andExpect(jsonPath("$.criticalInsights").value(1))
                .andExpect(jsonPath("$.insights", hasSize(4)))
                .andExpect(jsonPath("$.insights[0].severity")
                        .value("CRITICAL"))
                .andExpect(jsonPath("$.insights[1].severity")
                        .value("WARNING"))
                .andExpect(jsonPath("$.insights[2].severity")
                        .value("SUCCESS"))
                .andExpect(jsonPath("$.insights[3].severity")
                        .value("INFO"));
    }

    @Test
    @DisplayName("TC-05: Handle empty financial data")
    void shouldHandleEmptyFinancialData()
            throws Exception {

        FinancialInsightsDto emptyInsights =
                createEmptyFinancialInsights();

        mockInsights(emptyInsights, MONTH, YEAR);

        mockMvc.perform(periodRequest(""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(0))
                .andExpect(jsonPath("$.totalExpenses").value(0))
                .andExpect(jsonPath("$.netSavings").value(0))
                .andExpect(jsonPath("$.savingsRate").value(0))
                .andExpect(jsonPath("$.highestSpendingCategory")
                        .value("No Data"))
                .andExpect(jsonPath("$.healthScore.status")
                        .value("INSUFFICIENT_DATA"))
                .andExpect(jsonPath("$.healthScore.score")
                        .value(nullValue()))
                .andExpect(jsonPath("$.insights", hasSize(1)))
                .andExpect(jsonPath("$.insights[0].code")
                        .value("NO_FINANCIAL_DATA"))
                .andExpect(jsonPath("$.insights[0].severity")
                        .value("INFO"))
                .andExpect(jsonPath("$.totalInsights").value(1))
                .andExpect(jsonPath("$.informationalInsights")
                        .value(1))
                .andExpect(jsonPath("$.criticalInsights").value(0))
                .andExpect(jsonPath("$.warningInsights").value(0))
                .andExpect(jsonPath("$.positiveInsights").value(0));
    }

    // ==========================================
    // FINANCIAL HEALTH SCORE
    // ==========================================

    @Test
    @DisplayName("TC-06: Get financial health score")
    void shouldReturnFinancialHealthScore()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest("/health-score"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.score").value(82))
                .andExpect(jsonPath("$.status")
                        .value("EXCELLENT"))
                .andExpect(jsonPath("$.description")
                        .value(healthScore.description()))
                .andExpect(jsonPath("$.totalIncome")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.insights")
                        .doesNotHaveJsonPath());

        verify(financialInsightsService)
                .getFinancialInsights(user, MONTH, YEAR);
    }

    @Test
    @DisplayName("TC-07: Verify financial health score components")
    void shouldReturnAllHealthScoreComponents()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest("/health-score"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(82))
                .andExpect(jsonPath("$.savingsScore").value(35))
                .andExpect(jsonPath("$.expenseScore").value(20))
                .andExpect(jsonPath("$.budgetScore").value(15))
                .andExpect(jsonPath("$.trendScore").value(12));
    }

    @Test
    @DisplayName("TC-08: Handle insufficient financial health data")
    void shouldReturnNullScoreWhenDataIsInsufficient()
            throws Exception {

        mockInsights(
                createEmptyFinancialInsights(),
                MONTH,
                YEAR
        );

        mockMvc.perform(periodRequest("/health-score"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(nullValue()))
                .andExpect(jsonPath("$.status")
                        .value("INSUFFICIENT_DATA"))
                .andExpect(jsonPath("$.savingsScore").value(0))
                .andExpect(jsonPath("$.expenseScore").value(0))
                .andExpect(jsonPath("$.budgetScore").value(0))
                .andExpect(jsonPath("$.trendScore").value(0))
                .andExpect(jsonPath("$.description").isNotEmpty());
    }

    // ==========================================
    // PERSONALIZED RECOMMENDATIONS
    // ==========================================

    @Test
    @DisplayName("TC-09: Get all personalized recommendations")
    void shouldReturnAllRecommendations()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest("/recommendations"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].code")
                        .value(criticalInsight.code()))
                .andExpect(jsonPath("$[0].category")
                        .value(criticalInsight.category()))
                .andExpect(jsonPath("$[0].severity")
                        .value("CRITICAL"))
                .andExpect(jsonPath("$[0].title")
                        .value(criticalInsight.title()))
                .andExpect(jsonPath("$[0].message")
                        .value(criticalInsight.message()))
                .andExpect(jsonPath("$[0].recommendation")
                        .value(criticalInsight.recommendation()))
                .andExpect(jsonPath("$[1].severity")
                        .value("WARNING"))
                .andExpect(jsonPath("$[2].severity")
                        .value("SUCCESS"))
                .andExpect(jsonPath("$[3].severity")
                        .value("INFO"));
    }

    @Test
    @DisplayName("TC-10: Filter CRITICAL recommendations")
    void shouldFilterCriticalRecommendations()
            throws Exception {

        mockDefaultInsights();

        expectSingleRecommendation(
                "CRITICAL",
                criticalInsight
        );
    }

    @Test
    @DisplayName("TC-11: Filter WARNING recommendations")
    void shouldFilterWarningRecommendations()
            throws Exception {

        mockDefaultInsights();

        expectSingleRecommendation(
                "WARNING",
                warningInsight
        );
    }

    @Test
    @DisplayName("TC-12: Filter SUCCESS recommendations")
    void shouldFilterSuccessRecommendations()
            throws Exception {

        mockDefaultInsights();

        expectSingleRecommendation(
                "SUCCESS",
                successInsight
        );
    }

    @Test
    @DisplayName("TC-13: Filter INFO recommendations")
    void shouldFilterInformationalRecommendations()
            throws Exception {

        mockDefaultInsights();

        expectSingleRecommendation(
                "INFO",
                infoInsight
        );
    }

    @Test
    @DisplayName("TC-14: Severity filtering is case insensitive")
    void shouldSupportCaseInsensitiveSeverity()
            throws Exception {

        mockDefaultInsights();

        expectSingleRecommendation(
                "critical",
                criticalInsight
        );

        expectSingleRecommendation(
                "wArNiNg",
                warningInsight
        );

        expectSingleRecommendation(
                "success",
                successInsight
        );

        expectSingleRecommendation(
                "iNfO",
                infoInsight
        );

        verify(financialInsightsService, times(4))
                .getFinancialInsights(user, MONTH, YEAR);
    }

    @Test
    @DisplayName("TC-15: Handle severity whitespace and blank values")
    void shouldHandleSeverityWhitespace()
            throws Exception {

        mockDefaultInsights();

        expectSingleRecommendation(
                "  WARNING  ",
                warningInsight
        );

        expectSingleRecommendation(
                "  critical  ",
                criticalInsight
        );

        for (String severity : List.of("", "   ")) {

            mockMvc.perform(
                            periodRequest("/recommendations")
                                    .param("severity", severity)
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(4)));
        }

        verify(financialInsightsService, times(4))
                .getFinancialInsights(user, MONTH, YEAR);
    }

    @Test
    @DisplayName("TC-16: Reject invalid severity filters")
    void shouldRejectInvalidSeverity()
            throws Exception {

        for (String severity : List.of(
                "HIGH",
                "LOW",
                "ERROR",
                "UNKNOWN",
                "WARNING,CRITICAL",
                "123"
        )) {

            expectApiError(
                    mockMvc.perform(
                            periodRequest("/recommendations")
                                    .param("severity", severity)
                    ),
                    400,
                    "Bad Request",
                    "Severity must be CRITICAL, WARNING, "
                            + "SUCCESS or INFO",
                    BASE_URL + "/recommendations"
            );
        }

        verifyNoInteractions(
                userService,
                financialInsightsService
        );
    }

    @Test
    @DisplayName("TC-17: Handle empty recommendation results")
    void shouldReturnEmptyRecommendationsWhenNoMatchExists()
            throws Exception {

        mockInsights(
                createEmptyFinancialInsights(),
                MONTH,
                YEAR
        );

        mockMvc.perform(
                        periodRequest("/recommendations")
                                .param("severity", "CRITICAL")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(
                        periodRequest("/recommendations")
                                .param("severity", "WARNING")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(
                        periodRequest("/recommendations")
                                .param("severity", "INFO")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code")
                        .value("NO_FINANCIAL_DATA"));

        FinancialInsightsDto noRecommendations =
                createFinancialInsights(
                        MONTH,
                        YEAR,
                        healthScore,
                        monthlyComparison,
                        List.of()
                );

        when(financialInsightsService.getFinancialInsights(
                user,
                MONTH,
                YEAR
        )).thenReturn(noRecommendations);

        mockMvc.perform(periodRequest("/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // ==========================================
    // MONTH-OVER-MONTH COMPARISON
    // ==========================================

    @Test
    @DisplayName("TC-18: Get monthly financial comparison")
    void shouldReturnMonthlyFinancialComparison()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest("/comparison"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.currentMonth")
                        .value("January 2098"))
                .andExpect(jsonPath("$.previousMonth")
                        .value("December 2097"))
                .andExpect(jsonPath("$.currentIncome")
                        .value(50000.0))
                .andExpect(jsonPath("$.previousIncome")
                        .value(40000.0))
                .andExpect(jsonPath("$.currentExpenses")
                        .value(35000.0))
                .andExpect(jsonPath("$.previousExpenses")
                        .value(35000.0))
                .andExpect(jsonPath("$.currentSavings")
                        .value(15000.0))
                .andExpect(jsonPath("$.previousSavings")
                        .value(5000.0))
                .andExpect(jsonPath("$.healthScore")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.insights")
                        .doesNotHaveJsonPath());

        verify(financialInsightsService)
                .getFinancialInsights(user, MONTH, YEAR);
    }

    @Test
    @DisplayName("TC-19: Verify monthly percentage changes")
    void shouldReturnMonthlyPercentageChanges()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest("/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incomeChangePercentage")
                        .value(25.0))
                .andExpect(jsonPath("$.expenseChangePercentage")
                        .value(0.0))
                .andExpect(jsonPath("$.savingsChangePercentage")
                        .value(200.0));

        MonthlyComparisonDto negativeChange =
                new MonthlyComparisonDto(
                        "January 2098",
                        "December 2097",
                        money("40000.00"),
                        money("50000.00"),
                        money("-20.00"),
                        money("30000.00"),
                        money("40000.00"),
                        money("-25.00"),
                        money("10000.00"),
                        money("10000.00"),
                        money("0.00")
                );

        when(financialInsightsService.getFinancialInsights(
                user,
                MONTH,
                YEAR
        )).thenReturn(
                createFinancialInsights(
                        MONTH,
                        YEAR,
                        healthScore,
                        negativeChange,
                        List.of(warningInsight)
                )
        );

        mockMvc.perform(periodRequest("/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incomeChangePercentage")
                        .value(-20.0))
                .andExpect(jsonPath("$.expenseChangePercentage")
                        .value(-25.0))
                .andExpect(jsonPath("$.savingsChangePercentage")
                        .value(0.0));
    }

    @Test
    @DisplayName("TC-20: Handle unavailable comparison percentages")
    void shouldReturnNullComparisonPercentages()
            throws Exception {

        mockInsights(
                createEmptyFinancialInsights(),
                MONTH,
                YEAR
        );

        mockMvc.perform(periodRequest("/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incomeChangePercentage")
                        .value(nullValue()))
                .andExpect(jsonPath("$.expenseChangePercentage")
                        .value(nullValue()))
                .andExpect(jsonPath("$.savingsChangePercentage")
                        .value(nullValue()))
                .andExpect(jsonPath("$.previousIncome").value(0))
                .andExpect(jsonPath("$.previousExpenses").value(0))
                .andExpect(jsonPath("$.previousSavings").value(0));

        MonthlyComparisonDto negativeBaseline =
                new MonthlyComparisonDto(
                        "January 2098",
                        "December 2097",
                        money("50000.00"),
                        money("30000.00"),
                        money("66.67"),
                        money("35000.00"),
                        money("40000.00"),
                        money("-12.50"),
                        money("15000.00"),
                        money("-10000.00"),
                        null
                );

        when(financialInsightsService.getFinancialInsights(
                user,
                MONTH,
                YEAR
        )).thenReturn(
                createFinancialInsights(
                        MONTH,
                        YEAR,
                        healthScore,
                        negativeBaseline,
                        List.of(successInsight)
                )
        );

        mockMvc.perform(periodRequest("/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousSavings")
                        .value(-10000.0))
                .andExpect(jsonPath("$.savingsChangePercentage")
                        .value(nullValue()));
    }

    // ==========================================
    // SMART FINANCIAL ALERTS
    // ==========================================

    @Test
    @DisplayName("TC-21: Return only CRITICAL and WARNING alerts")
    void shouldReturnOnlyCriticalAndWarningAlerts()
            throws Exception {

        mockDefaultInsights();

        mockMvc.perform(periodRequest("/alerts"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].severity")
                        .value("CRITICAL"))
                .andExpect(jsonPath("$[0].code")
                        .value(criticalInsight.code()))
                .andExpect(jsonPath("$[1].severity")
                        .value("WARNING"))
                .andExpect(jsonPath("$[1].code")
                        .value(warningInsight.code()));

        verify(financialInsightsService)
                .getFinancialInsights(user, MONTH, YEAR);
    }

    @Test
    @DisplayName("TC-22: Handle empty financial alerts")
    void shouldReturnEmptyAlertsWhenNoRiskExists()
            throws Exception {

        FinancialInsightsDto safeInsights =
                createFinancialInsights(
                        MONTH,
                        YEAR,
                        healthScore,
                        monthlyComparison,
                        List.of(
                                successInsight,
                                infoInsight
                        )
                );

        mockInsights(safeInsights, MONTH, YEAR);

        mockMvc.perform(periodRequest("/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(0)));

        when(financialInsightsService.getFinancialInsights(
                user,
                MONTH,
                YEAR
        )).thenReturn(
                createEmptyFinancialInsights()
        );

        mockMvc.perform(periodRequest("/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // ==========================================
    // REPORTING PERIOD VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-23: Default and custom reporting periods")
    void shouldResolveDefaultAndCustomPeriods()
            throws Exception {

        YearMonth current = YearMonth.now();

        when(userService.findByEmail(EMAIL))
                .thenReturn(user);

        when(financialInsightsService.getFinancialInsights(
                eq(user),
                anyInt(),
                anyInt()
        )).thenAnswer(invocation -> {

            int selectedMonth = invocation.getArgument(1);

            int selectedYear = invocation.getArgument(2);

            return createFinancialInsights(
                    selectedMonth,
                    selectedYear,
                    healthScore,
                    monthlyComparison,
                    List.of(
                            criticalInsight,
                            warningInsight,
                            successInsight,
                            infoInsight
                    )
            );
        });

        // Default month and year.

        mockMvc.perform(authenticatedRequest(""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month")
                        .value(current.getMonthValue()))
                .andExpect(jsonPath("$.year")
                        .value(current.getYear()));

        // Custom month and default year.

        mockMvc.perform(
                        authenticatedRequest("")
                                .param("month", "6")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value(6))
                .andExpect(jsonPath("$.year")
                        .value(current.getYear()));

        // Default month and custom year.

        mockMvc.perform(
                        authenticatedRequest("")
                                .param("year", "2099")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month")
                        .value(current.getMonthValue()))
                .andExpect(jsonPath("$.year").value(2099));

        // Minimum valid reporting period.

        mockMvc.perform(
                        authenticatedRequest("")
                                .param("month", "1")
                                .param("year", "2000")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value(1))
                .andExpect(jsonPath("$.year").value(2000));

        // Maximum valid reporting period.

        mockMvc.perform(
                        authenticatedRequest("")
                                .param("month", "12")
                                .param("year", "2100")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value(12))
                .andExpect(jsonPath("$.year").value(2100));

        // Verify all five endpoints use the selected period.

        for (String endpoint : allEndpoints()) {

            mockMvc.perform(
                            authenticatedRequest(endpoint)
                                    .param("month", "8")
                                    .param("year", "2097")
                    )
                    .andExpect(status().isOk());
        }

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        current.getMonthValue(),
                        current.getYear()
                );

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        6,
                        current.getYear()
                );

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        current.getMonthValue(),
                        2099
                );

        verify(financialInsightsService)
                .getFinancialInsights(user, 1, 2000);

        verify(financialInsightsService)
                .getFinancialInsights(user, 12, 2100);

        verify(financialInsightsService, times(5))
                .getFinancialInsights(user, 8, 2097);

        verify(userService, times(10))
                .findByEmail(EMAIL);
    }

    @Test
    @DisplayName("TC-24: Reject invalid reporting periods and types")
    void shouldRejectInvalidReportingPeriods()
            throws Exception {

        when(userService.findByEmail(EMAIL))
                .thenReturn(user);

        for (String endpoint : allEndpoints()) {

            // Invalid month boundaries.

            for (String invalidMonth : List.of(
                    "0",
                    "-1",
                    "13"
            )) {

                expectApiError(
                        mockMvc.perform(
                                authenticatedRequest(endpoint)
                                        .param("month", invalidMonth)
                                        .param("year", "2098")
                        ),
                        400,
                        "Bad Request",
                        "Month must be between 1 and 12",
                        BASE_URL + endpoint
                );
            }

            // Invalid year boundaries.

            for (String invalidYear : List.of(
                    "1999",
                    "2101"
            )) {

                expectApiError(
                        mockMvc.perform(
                                authenticatedRequest(endpoint)
                                        .param("month", "1")
                                        .param("year", invalidYear)
                        ),
                        400,
                        "Bad Request",
                        "Year must be between 2000 and 2100",
                        BASE_URL + endpoint
                );
            }

            // Invalid parameter types.

            expectApiError(
                    mockMvc.perform(
                            authenticatedRequest(endpoint)
                                    .param("month", "abc")
                                    .param("year", "2098")
                    ),
                    400,
                    "Bad Request",
                    "Invalid value for parameter: month",
                    BASE_URL + endpoint
            );

            expectApiError(
                    mockMvc.perform(
                            authenticatedRequest(endpoint)
                                    .param("month", "1")
                                    .param("year", "abc")
                    ),
                    400,
                    "Bad Request",
                    "Invalid value for parameter: year",
                    BASE_URL + endpoint
            );
        }

        // User resolution occurs before range validation.
        // Invalid parameter types fail before controller invocation.

        verify(userService, times(25))
                .findByEmail(EMAIL);

        verifyNoInteractions(financialInsightsService);
    }

    // ==========================================
    // AUTHENTICATED USER PROTECTION
    // ==========================================

    @Test
    @DisplayName("TC-25: Protect authenticated user identity")
    void shouldProtectAuthenticatedUserIdentity()
            throws Exception {

        mockDefaultInsights();

        for (String endpoint : allEndpoints()) {

            // Untrusted query parameters must not change
            // the authenticated user's identity.

            mockMvc.perform(
                            periodRequest(endpoint)
                                    .param("userId", "2")
                                    .param("user.id", "2")
                                    .param(
                                            "email",
                                            anotherUser.getEmail()
                                    )
                                    .param(
                                            "user.email",
                                            anotherUser.getEmail()
                                    )
                                    .param(
                                            "userName",
                                            anotherUser.getName()
                                    )
                                    .param("role", "ROLE_ADMIN")
                                    .param("user.role", "ROLE_ADMIN")
                    )
                    .andExpect(status().isOk());

            // Missing principal must be rejected.

            expectApiError(
                    mockMvc.perform(
                            get(BASE_URL + endpoint)
                                    .param("month", "1")
                                    .param("year", "2098")
                                    .accept(
                                            MediaType.APPLICATION_JSON
                                    )
                    ),
                    401,
                    "Unauthorized",
                    "Authentication is required",
                    BASE_URL + endpoint
            );
        }

        verify(userService, times(5))
                .findByEmail(EMAIL);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());

        verify(financialInsightsService, times(5))
                .getFinancialInsights(user, MONTH, YEAR);

        verify(financialInsightsService, never())
                .getFinancialInsights(
                        eq(anotherUser),
                        anyInt(),
                        anyInt()
                );

        verifyNoMoreInteractions(
                userService,
                financialInsightsService
        );
    }

    // ==========================================
    // MOCKING HELPERS
    // ==========================================

    private void mockDefaultInsights() {

        mockInsights(
                financialInsights,
                MONTH,
                YEAR
        );
    }

    private void mockInsights(
            FinancialInsightsDto insights,
            int month,
            int year
    ) {

        when(userService.findByEmail(EMAIL))
                .thenReturn(user);

        when(financialInsightsService.getFinancialInsights(
                user,
                month,
                year
        )).thenReturn(insights);
    }

    // ==========================================
    // REQUEST HELPERS
    // ==========================================

    private MockHttpServletRequestBuilder authenticatedRequest(
            String endpoint
    ) {

        return get(BASE_URL + endpoint)
                .principal(principal)
                .accept(MediaType.APPLICATION_JSON);
    }

    private MockHttpServletRequestBuilder periodRequest(
            String endpoint
    ) {

        return authenticatedRequest(endpoint)
                .param("month", String.valueOf(MONTH))
                .param("year", String.valueOf(YEAR));
    }

    private List<String> allEndpoints() {

        return List.of(
                "",
                "/health-score",
                "/recommendations",
                "/comparison",
                "/alerts"
        );
    }

    // ==========================================
    // ASSERTION HELPERS
    // ==========================================

    private void expectSingleRecommendation(
            String severity,
            FinancialInsightDto expected
    ) throws Exception {

        mockMvc.perform(
                        periodRequest("/recommendations")
                                .param("severity", severity)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code")
                        .value(expected.code()))
                .andExpect(jsonPath("$[0].category")
                        .value(expected.category()))
                .andExpect(jsonPath("$[0].severity")
                        .value(expected.severity()))
                .andExpect(jsonPath("$[0].title")
                        .value(expected.title()))
                .andExpect(jsonPath("$[0].message")
                        .value(expected.message()))
                .andExpect(jsonPath("$[0].recommendation")
                        .value(expected.recommendation()));
    }

    private void expectApiError(
            ResultActions result,
            int expectedStatus,
            String expectedError,
            String expectedMessage,
            String expectedPath
    ) throws Exception {

        result.andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))
                .andExpect(jsonPath("$.error")
                        .value(expectedError))
                .andExpect(jsonPath("$.message")
                        .value(expectedMessage))
                .andExpect(jsonPath("$.path")
                        .value(expectedPath))
                .andExpect(jsonPath("$.validationErrors").isMap())
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    // ==========================================
    // TEST DATA FACTORY
    // ==========================================

    private User createUser(
            Long id,
            String name,
            String email
    ) {

        User testUser = new User();

        testUser.setId(id);
        testUser.setName(name);
        testUser.setEmail(email);
        testUser.setPassword("encoded-test-password");
        testUser.setRole("ROLE_USER");

        return testUser;
    }

    private FinancialInsightsDto createFinancialInsights(
            int month,
            int year,
            FinancialHealthScoreDto score,
            MonthlyComparisonDto comparison,
            List<FinancialInsightDto> insights
    ) {

        String monthLabel = YearMonth.of(year, month)
                .format(
                        DateTimeFormatter.ofPattern(
                                "MMMM yyyy",
                                Locale.ENGLISH
                        )
                );

        return new FinancialInsightsDto(
                user.getName(),
                month,
                year,
                monthLabel,
                money("50000.00"),
                money("35000.00"),
                money("15000.00"),
                money("30.00"),
                "Food",
                money("12000.00"),
                score,
                comparison,
                List.copyOf(insights),
                insights.size(),
                countSeverity(insights, "SUCCESS"),
                countSeverity(insights, "INFO"),
                countSeverity(insights, "WARNING"),
                countSeverity(insights, "CRITICAL")
        );
    }

    private FinancialInsightsDto createEmptyFinancialInsights() {

        FinancialHealthScoreDto insufficientScore =
                new FinancialHealthScoreDto(
                        null,
                        "INSUFFICIENT_DATA",
                        0,
                        0,
                        0,
                        0,
                        "Record income and financial transactions "
                                + "to calculate your financial health score."
                );

        MonthlyComparisonDto emptyComparison =
                new MonthlyComparisonDto(
                        "January 2098",
                        "December 2097",
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null
                );

        FinancialInsightDto noDataInsight =
                new FinancialInsightDto(
                        "NO_FINANCIAL_DATA",
                        "GENERAL",
                        "INFO",
                        "Start Your Financial Journey",
                        "No income or expense transactions "
                                + "are available for this reporting period.",
                        "Record your income and expenses "
                                + "to unlock personalized financial insights."
                );

        return new FinancialInsightsDto(
                user.getName(),
                MONTH,
                YEAR,
                "January 2098",
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "No Data",
                BigDecimal.ZERO,
                insufficientScore,
                emptyComparison,
                List.of(noDataInsight),
                1L,
                0L,
                1L,
                0L,
                0L
        );
    }

    private long countSeverity(
            List<FinancialInsightDto> insights,
            String severity
    ) {

        return insights.stream()
                .filter(insight ->
                        severity.equals(insight.severity())
                )
                .count();
    }

    private BigDecimal money(String value) {

        return new BigDecimal(value);
    }
}
