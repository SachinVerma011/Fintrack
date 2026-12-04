package com.expensetracker.service;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.dto.FinancialHealthScoreDto;
import com.expensetracker.dto.FinancialInsightDto;
import com.expensetracker.dto.FinancialInsightsDto;
import com.expensetracker.dto.MonthlyComparisonDto;
import com.expensetracker.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Financial Insights Service Unit Tests")
class FinancialInsightsServiceTest {

    @Mock
    private AnalyticsService analyticsService;

    @Mock
    private BudgetService budgetService;

    @InjectMocks
    private FinancialInsightsService financialInsightsService;

    private static final int MONTH = 1;

    private static final int YEAR = 2098;

    private static final YearMonth PERIOD =
            YearMonth.of(YEAR, MONTH);

    private static final BigDecimal ZERO =
            BigDecimal.ZERO;

    private User user;

    private User anotherUser;

    @BeforeEach
    void setUp() {

        user = createUser(
                1L,
                "FinTrack Test User",
                "test@fintrack.example"
        );

        anotherUser = createUser(
                2L,
                "Another User",
                "another@fintrack.example"
        );
    }

    // ==========================================
    // FINANCIAL HEALTH SCORE TESTS
    // ==========================================

    @Test
    @DisplayName("TC-01: Calculate maximum health score")
    void shouldCalculateMaximumHealthScore() {

        FinancialInsightsDto result = generate(
                analytics("50000", "25000"),
                analytics("50000", "30000"),
                List.of(budget(1L, "SAFE"))
        );

        assertHealthScore(
                result,
                100,
                "EXCELLENT",
                40,
                25,
                20,
                15
        );
    }

    @Test
    @DisplayName("TC-02: Calculate excellent health score")
    void shouldCalculateExcellentHealthScore() {

        FinancialInsightsDto result = generate(
                analytics("50000", "35000"),
                analytics("50000", "40000"),
                List.of(budget(1L, "SAFE"))
        );

        assertHealthScore(
                result,
                95,
                "EXCELLENT",
                40,
                20,
                20,
                15
        );
    }

    @Test
    @DisplayName("TC-03: Calculate good health score")
    void shouldCalculateGoodHealthScore() {

        FinancialInsightsDto result = generate(
                analytics("50000", "40000"),
                analytics("50000", "40000"),
                List.of(budget(1L, "WARNING"))
        );

        assertHealthScore(
                result,
                74,
                "GOOD",
                35,
                15,
                12,
                12
        );
    }

    @Test
    @DisplayName("TC-04: Calculate moderate health score")
    void shouldCalculateModerateHealthScore() {

        FinancialInsightsDto result = generate(
                analytics("50000", "45000"),
                analytics("50000", "45000"),
                List.of(budget(1L, "LIMIT_REACHED"))
        );

        assertHealthScore(
                result,
                57,
                "MODERATE",
                25,
                15,
                5,
                12
        );
    }

    @Test
    @DisplayName("TC-05: Calculate needs improvement score")
    void shouldCalculateNeedsImprovementScore() {

        FinancialInsightsDto result = generate(
                analytics("50000", "47500"),
                analytics("50000", "40000"),
                List.of(budget(1L, "EXCEEDED"))
        );

        assertHealthScore(
                result,
                24,
                "NEEDS_IMPROVEMENT",
                15,
                5,
                0,
                4
        );
    }

    @Test
    @DisplayName("TC-06: Calculate critical health score")
    void shouldCalculateCriticalHealthScore() {

        FinancialInsightsDto result = generate(
                analytics("30000", "50000"),
                analytics("30000", "30000"),
                List.of(budget(1L, "EXCEEDED"))
        );

        assertHealthScore(
                result,
                0,
                "CRITICAL",
                0,
                0,
                0,
                0
        );
    }

    @Test
    @DisplayName("TC-07: Handle insufficient income data")
    void shouldHandleInsufficientIncomeData() {

        FinancialInsightsDto result = generate(
                analytics("0", "10000"),
                analytics("0", "5000"),
                List.of()
        );

        FinancialHealthScoreDto health =
                result.healthScore();

        assertNull(health.score());

        assertEquals(
                "INSUFFICIENT_DATA",
                health.status()
        );

        assertAll(
                () -> assertEquals(0, health.savingsScore()),
                () -> assertEquals(0, health.expenseScore()),
                () -> assertEquals(0, health.budgetScore()),
                () -> assertEquals(0, health.trendScore())
        );

        assertNotNull(health.description());
    }

    @Test
    @DisplayName("TC-08: Apply neutral budget and trend scores")
    void shouldApplyNeutralScores() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("0", "0"),
                List.of()
        );

        assertHealthScore(
                result,
                83,
                "EXCELLENT",
                40,
                25,
                10,
                8
        );

        assertTrue(
                result.healthScore()
                        .description()
                        .contains("neutral budget points")
        );

        assertTrue(
                result.healthScore()
                        .description()
                        .contains("neutral trend points")
        );
    }

    // ==========================================
    // SAVINGS RECOMMENDATION TESTS
    // ==========================================

    @Test
    @DisplayName("TC-09: Generate excellent savings insight")
    void shouldGenerateExcellentSavingsInsight() {

        FinancialInsightsDto result = generate(
                analytics("50000", "35000")
        );

        assertInsight(
                result,
                "EXCELLENT_SAVINGS",
                "SUCCESS"
        );

        assertMoney("30.00", result.savingsRate());
    }

    @Test
    @DisplayName("TC-10: Generate healthy savings insight")
    void shouldGenerateHealthySavingsInsight() {

        FinancialInsightsDto result = generate(
                analytics("50000", "40000")
        );

        assertInsight(
                result,
                "HEALTHY_SAVINGS",
                "SUCCESS"
        );

        assertMoney("20.00", result.savingsRate());
    }

    @Test
    @DisplayName("TC-11: Generate moderate savings insight")
    void shouldGenerateModerateSavingsInsight() {

        FinancialInsightsDto result = generate(
                analytics("50000", "45000")
        );

        assertInsight(
                result,
                "MODERATE_SAVINGS",
                "INFO"
        );

        assertMoney("10.00", result.savingsRate());
    }

    @Test
    @DisplayName("TC-12: Generate low savings warning")
    void shouldGenerateLowSavingsWarning() {

        FinancialInsightsDto result = generate(
                analytics("50000", "47500")
        );

        FinancialInsightDto insight = assertInsight(
                result,
                "LOW_SAVINGS_RATE",
                "WARNING"
        );

        assertMoney("5.00", result.savingsRate());

        assertTrue(
                insight.message().contains("7,500.00")
        );
    }

    @Test
    @DisplayName("TC-13: Generate negative savings alert")
    void shouldGenerateNegativeSavingsAlert() {

        FinancialInsightsDto result = generate(
                analytics("30000", "40000")
        );

        assertInsight(
                result,
                "NEGATIVE_SAVINGS",
                "CRITICAL"
        );

        assertMoney("-10000", result.netSavings());
    }

    @Test
    @DisplayName("TC-14: Handle zero savings")
    void shouldHandleZeroSavings() {

        FinancialInsightsDto result = generate(
                analytics("50000", "50000")
        );

        assertMoney("0", result.netSavings());

        assertMoney("0", result.savingsRate());

        assertInsight(
                result,
                "LOW_SAVINGS_RATE",
                "WARNING"
        );

        assertNoInsight(
                result,
                "NEGATIVE_SAVINGS"
        );
    }

    // ==========================================
    // EXPENSE ANALYSIS TESTS
    // ==========================================

    @Test
    @DisplayName("TC-15: Generate expenses exceed income alert")
    void shouldGenerateExpensesExceedIncomeAlert() {

        FinancialInsightsDto result = generate(
                analytics("30000", "40000")
        );

        assertInsight(
                result,
                "EXPENSES_EXCEED_INCOME",
                "CRITICAL"
        );
    }

    @Test
    @DisplayName("TC-16: Generate high expense ratio warning")
    void shouldGenerateHighExpenseRatioWarning() {

        FinancialInsightsDto result = generate(
                analytics("50000", "45000")
        );

        assertInsight(
                result,
                "HIGH_EXPENSE_RATIO",
                "WARNING"
        );

        assertNoInsight(
                result,
                "EXPENSES_EXCEED_INCOME"
        );
    }

    @Test
    @DisplayName("TC-17: Generate controlled expenses insight")
    void shouldGenerateControlledExpensesInsight() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000")
        );

        assertInsight(
                result,
                "CONTROLLED_EXPENSES",
                "SUCCESS"
        );
    }

    @Test
    @DisplayName("TC-18: Detect spending category concentration")
    void shouldDetectSpendingCategoryConcentration() {

        FinancialInsightsDto result = generate(
                analytics(
                        "50000",
                        "30000",
                        "Food",
                        "15000"
                )
        );

        FinancialInsightDto insight = assertInsight(
                result,
                "HIGH_CATEGORY_CONCENTRATION",
                "INFO"
        );

        assertEquals(
                "Food",
                result.highestSpendingCategory()
        );

        assertMoney(
                "15000",
                result.highestCategoryAmount()
        );

        assertTrue(
                insight.message().contains("50.00%")
        );
    }

    // ==========================================
    // BUDGET ALERT TESTS
    // ==========================================

    @Test
    @DisplayName("TC-19: Recommend creating a budget")
    void shouldRecommendCreatingBudget() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000")
        );

        assertInsight(
                result,
                "NO_BUDGET_CONFIGURED",
                "INFO"
        );

        assertEquals(
                10,
                result.healthScore().budgetScore()
        );
    }

    @Test
    @DisplayName("TC-20: Generate all budgets safe insight")
    void shouldGenerateAllBudgetsSafeInsight() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("50000", "30000"),
                List.of(
                        budget(1L, "SAFE"),
                        budget(2L, "SAFE")
                )
        );

        assertInsight(
                result,
                "ALL_BUDGETS_SAFE",
                "SUCCESS"
        );

        assertEquals(
                20,
                result.healthScore().budgetScore()
        );
    }

    @Test
    @DisplayName("TC-21: Generate budget warning")
    void shouldGenerateBudgetWarning() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("50000", "30000"),
                List.of(budget(101L, "WARNING"))
        );

        assertInsight(
                result,
                "BUDGET_WARNING_101",
                "WARNING"
        );

        assertEquals(
                12,
                result.healthScore().budgetScore()
        );

        assertNoInsight(
                result,
                "ALL_BUDGETS_SAFE"
        );
    }

    @Test
    @DisplayName("TC-22: Generate budget limit reached warning")
    void shouldGenerateBudgetLimitReachedWarning() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("50000", "30000"),
                List.of(
                        budget(102L, "LIMIT_REACHED")
                )
        );

        assertInsight(
                result,
                "BUDGET_LIMIT_102",
                "WARNING"
        );

        assertEquals(
                5,
                result.healthScore().budgetScore()
        );
    }

    @Test
    @DisplayName("TC-23: Generate exceeded budget alert")
    void shouldGenerateExceededBudgetAlert() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("50000", "30000"),
                List.of(
                        budget(103L, "EXCEEDED")
                )
        );

        FinancialInsightDto insight = assertInsight(
                result,
                "BUDGET_EXCEEDED_103",
                "CRITICAL"
        );

        assertEquals(
                0,
                result.healthScore().budgetScore()
        );

        assertTrue(
                insight.message().contains("2,000.00")
        );
    }

    // ==========================================
    // MONTHLY COMPARISON TESTS
    // ==========================================

    @Test
    @DisplayName("TC-24: Calculate income growth percentage")
    void shouldCalculateIncomeGrowthPercentage() {

        FinancialInsightsDto result = generate(
                analytics("60000", "30000"),
                analytics("50000", "30000"),
                List.of()
        );

        MonthlyComparisonDto comparison =
                result.monthlyComparison();

        assertMoney(
                "20.00",
                comparison.incomeChangePercentage()
        );

        assertInsight(
                result,
                "INCOME_GROWTH",
                "SUCCESS"
        );
    }

    @Test
    @DisplayName("TC-25: Calculate expense growth percentage")
    void shouldCalculateExpenseGrowthPercentage() {

        FinancialInsightsDto result = generate(
                analytics("50000", "36000"),
                analytics("50000", "30000"),
                List.of()
        );

        assertMoney(
                "20.00",
                result.monthlyComparison()
                        .expenseChangePercentage()
        );

        assertInsight(
                result,
                "EXPENSE_GROWTH_ALERT",
                "WARNING"
        );
    }

    @Test
    @DisplayName("TC-26: Calculate expense reduction percentage")
    void shouldCalculateExpenseReductionPercentage() {

        FinancialInsightsDto result = generate(
                analytics("50000", "27000"),
                analytics("50000", "30000"),
                List.of()
        );

        assertMoney(
                "-10.00",
                result.monthlyComparison()
                        .expenseChangePercentage()
        );

        assertInsight(
                result,
                "EXPENSE_REDUCTION",
                "SUCCESS"
        );

        assertEquals(
                15,
                result.healthScore().trendScore()
        );
    }

    @Test
    @DisplayName("TC-27: Calculate savings growth percentage")
    void shouldCalculateSavingsGrowthPercentage() {

        FinancialInsightsDto result = generate(
                analytics("50000", "25000"),
                analytics("50000", "30000"),
                List.of()
        );

        MonthlyComparisonDto comparison =
                result.monthlyComparison();

        assertMoney(
                "25000",
                comparison.currentSavings()
        );

        assertMoney(
                "20000",
                comparison.previousSavings()
        );

        assertMoney(
                "25.00",
                comparison.savingsChangePercentage()
        );

        assertInsight(
                result,
                "SAVINGS_IMPROVED",
                "SUCCESS"
        );
    }

    @Test
    @DisplayName("TC-28: Handle zero and negative baselines")
    void shouldHandleInvalidComparisonBaselines() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("0", "10000"),
                List.of()
        );

        MonthlyComparisonDto comparison =
                result.monthlyComparison();

        assertNull(
                comparison.incomeChangePercentage()
        );

        assertNull(
                comparison.savingsChangePercentage()
        );

        assertMoney(
                "200.00",
                comparison.expenseChangePercentage()
        );

        assertInsight(
                result,
                "SAVINGS_IMPROVED",
                "SUCCESS"
        );
    }

    // ==========================================
    // SMART INSIGHT GENERATION TESTS
    // ==========================================

    @Test
    @DisplayName("TC-29: Handle empty financial records")
    void shouldHandleEmptyFinancialRecords() {

        FinancialInsightsDto result = generate(
                analytics("0", "0")
        );

        assertEquals(
                1L,
                result.totalInsights()
        );

        assertEquals(
                1L,
                result.informationalInsights()
        );

        assertEquals(
                0L,
                result.criticalInsights()
        );

        assertNull(
                result.healthScore().score()
        );

        assertInsight(
                result,
                "NO_FINANCIAL_DATA",
                "INFO"
        );
    }

    @Test
    @DisplayName("TC-30: Generate missing income warning")
    void shouldGenerateMissingIncomeWarning() {

        FinancialInsightsDto result = generate(
                analytics("0", "5000")
        );

        assertInsight(
                result,
                "NO_RECORDED_INCOME",
                "WARNING"
        );

        assertEquals(
                "INSUFFICIENT_DATA",
                result.healthScore().status()
        );
    }

    @Test
    @DisplayName("TC-31: Generate missing previous month insight")
    void shouldGenerateMissingPreviousMonthInsight() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000")
        );

        assertInsight(
                result,
                "NO_PREVIOUS_MONTH_DATA",
                "INFO"
        );

        assertNull(
                result.monthlyComparison()
                        .expenseChangePercentage()
        );
    }

    @Test
    @DisplayName("TC-32: Generate new expense baseline insight")
    void shouldGenerateNewExpenseBaselineInsight() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("50000", "0"),
                List.of()
        );

        assertInsight(
                result,
                "NEW_EXPENSE_BASELINE",
                "INFO"
        );

        assertNull(
                result.monthlyComparison()
                        .expenseChangePercentage()
        );

        assertEquals(
                8,
                result.healthScore().trendScore()
        );
    }

    // ==========================================
    // SEVERITY SORTING AND COUNTS
    // ==========================================

    @Test
    @DisplayName("TC-33: Sort insights by severity")
    void shouldSortInsightsBySeverity() {

        FinancialInsightsDto result = generate(
                analytics("30000", "40000"),
                analytics("20000", "20000"),
                List.of(
                        budget(1L, "EXCEEDED"),
                        budget(2L, "WARNING")
                )
        );

        List<FinancialInsightDto> insights =
                result.insights();

        assertFalse(insights.isEmpty());

        assertEquals(
                "CRITICAL",
                insights.get(0).severity()
        );

        for (int i = 1; i < insights.size(); i++) {

            int previousPriority = severityPriority(
                    insights.get(i - 1).severity()
            );

            int currentPriority = severityPriority(
                    insights.get(i).severity()
            );

            assertTrue(
                    previousPriority <= currentPriority,
                    "Insights must be sorted by severity"
            );
        }
    }

    @Test
    @DisplayName("TC-34: Calculate insight counts accurately")
    void shouldCalculateInsightCountsAccurately() {

        FinancialInsightsDto result = generate(
                analytics("30000", "40000"),
                analytics("20000", "20000"),
                List.of(
                        budget(1L, "EXCEEDED"),
                        budget(2L, "WARNING")
                )
        );

        assertEquals(
                result.insights().size(),
                result.totalInsights()
        );

        assertEquals(
                countSeverity(result, "SUCCESS"),
                result.positiveInsights()
        );

        assertEquals(
                countSeverity(result, "INFO"),
                result.informationalInsights()
        );

        assertEquals(
                countSeverity(result, "WARNING"),
                result.warningInsights()
        );

        assertEquals(
                countSeverity(result, "CRITICAL"),
                result.criticalInsights()
        );

        long sum =
                result.positiveInsights()
                + result.informationalInsights()
                + result.warningInsights()
                + result.criticalInsights();

        assertEquals(
                result.totalInsights(),
                sum
        );
    }

    @Test
    @DisplayName("TC-35: Return immutable insights list")
    void shouldReturnImmutableInsightsList() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000")
        );

        assertFalse(result.insights().isEmpty());

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.insights().clear()
        );
    }

    // ==========================================
    // INPUT VALIDATION AND EDGE CASES
    // ==========================================

    @Test
    @DisplayName("TC-36: Reject null user")
    void shouldRejectNullUser() {

        NullPointerException exception =
                assertThrows(
                        NullPointerException.class,
                        () -> financialInsightsService
                                .getFinancialInsights(
                                        null,
                                        MONTH,
                                        YEAR
                                )
                );

        assertEquals(
                "User is required",
                exception.getMessage()
        );

        verifyNoInteractions(
                analyticsService,
                budgetService
        );
    }

    @Test
    @DisplayName("TC-37: Reject unregistered user")
    void shouldRejectUnregisteredUser() {

        User unregisteredUser = new User();

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> financialInsightsService
                                .getFinancialInsights(
                                        unregisteredUser,
                                        MONTH,
                                        YEAR
                                )
                );

        assertEquals(
                "A registered user is required",
                exception.getMessage()
        );

        verifyNoInteractions(
                analyticsService,
                budgetService
        );
    }

    @Test
    @DisplayName("TC-38: Reject invalid month values")
    void shouldRejectInvalidMonthValues() {

        for (int invalidMonth : new int[]{0, 13}) {

            IllegalArgumentException exception =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> financialInsightsService
                                    .getFinancialInsights(
                                            user,
                                            invalidMonth,
                                            YEAR
                                    )
                    );

            assertEquals(
                    "Month must be between 1 and 12",
                    exception.getMessage()
            );
        }

        verifyNoInteractions(
                analyticsService,
                budgetService
        );
    }

    @Test
    @DisplayName("TC-39: Reject invalid year values")
    void shouldRejectInvalidYearValues() {

        for (int invalidYear : new int[]{1999, 2101}) {

            IllegalArgumentException exception =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> financialInsightsService
                                    .getFinancialInsights(
                                            user,
                                            MONTH,
                                            invalidYear
                                    )
                    );

            assertEquals(
                    "Year must be between 2000 and 2100",
                    exception.getMessage()
            );
        }

        verifyNoInteractions(
                analyticsService,
                budgetService
        );
    }

    // ==========================================
    // USER DATA ISOLATION TEST
    // ==========================================

    @Test
    @DisplayName("TC-40: Verify user isolation and year boundary")
    void shouldMaintainUserDataIsolation() {

        FinancialInsightsDto result = generate(
                analytics("50000", "30000"),
                analytics("40000", "25000"),
                List.of(budget(1L, "SAFE"))
        );

        assertEquals(
                user.getName(),
                result.userName()
        );

        assertEquals(
                Integer.valueOf(MONTH),
                result.month()
        );

        assertEquals(
                Integer.valueOf(YEAR),
                result.year()
        );

        assertEquals(
                "January 2098",
                result.monthLabel()
        );

        assertEquals(
                "January 2098",
                result.monthlyComparison()
                        .currentMonth()
        );

        assertEquals(
                "December 2097",
                result.monthlyComparison()
                        .previousMonth()
        );

        assertMoney(
                "50000",
                result.totalIncome()
        );

        assertMoney(
                "30000",
                result.totalExpenses()
        );

        assertMoney(
                "20000",
                result.netSavings()
        );

        verify(analyticsService)
                .getAnalytics(user, 1, 2098);

        verify(analyticsService)
                .getAnalytics(user, 12, 2097);

        verify(budgetService)
                .getBudgetSummaries(user, 1, 2098);

        verify(analyticsService, never())
                .getAnalytics(
                        eq(anotherUser),
                        anyInt(),
                        anyInt()
                );

        verify(budgetService, never())
                .getBudgetSummaries(
                        eq(anotherUser),
                        anyInt(),
                        anyInt()
                );

        verifyNoMoreInteractions(
                analyticsService,
                budgetService
        );
    }

    // ==========================================
    // HELPER: CREATE USER
    // ==========================================

    private User createUser(
            Long id,
            String name,
            String email
    ) {

        User result = new User();

        result.setId(id);
        result.setName(name);
        result.setEmail(email);
        result.setPassword("test-password");
        result.setRole("ROLE_USER");

        return result;
    }

    // ==========================================
    // HELPER: CREATE ANALYTICS DTO
    // ==========================================

    private AnalyticsDto analytics(
            String income,
            String expenses
    ) {

        return analytics(
                income,
                expenses,
                "No Data",
                "0"
        );
    }

    private AnalyticsDto analytics(
            String incomeValue,
            String expenseValue,
            String highestCategory,
            String highestAmount
    ) {

        BigDecimal income =
                new BigDecimal(incomeValue);

        BigDecimal expenses =
                new BigDecimal(expenseValue);

        BigDecimal savings =
                income.subtract(expenses);

        BigDecimal savingsRate =
                income.signum() == 0
                        ? ZERO
                        : savings
                                .multiply(
                                        BigDecimal.valueOf(100)
                                )
                                .divide(
                                        income,
                                        2,
                                        RoundingMode.HALF_UP
                                );

        BigDecimal averageDailySpending =
                expenses.divide(
                        BigDecimal.valueOf(31),
                        2,
                        RoundingMode.HALF_UP
                );

        BigDecimal categoryAmount =
                new BigDecimal(highestAmount);

        Map<String, BigDecimal> categoryExpenses =
                categoryAmount.signum() > 0
                        ? Map.of(
                                highestCategory,
                                categoryAmount
                        )
                        : Map.of();

        Map<String, BigDecimal> incomeSources =
                income.signum() > 0
                        ? Map.of("Salary", income)
                        : Map.of();

        String status;

        if (income.signum() == 0
                && expenses.signum() == 0) {

            status = "NO_DATA";

        } else if (income.signum() == 0) {

            status = "NO_INCOME";

        } else if (expenses.compareTo(income) > 0) {

            status = "DEFICIT";

        } else if (savingsRate.compareTo(
                BigDecimal.valueOf(20)) >= 0) {

            status = "HEALTHY";

        } else if (savingsRate.compareTo(
                BigDecimal.valueOf(10)) >= 0) {

            status = "MODERATE";

        } else {

            status = "NEEDS_ATTENTION";
        }

        return new AnalyticsDto(
                income,
                expenses,
                savings,
                savingsRate,
                averageDailySpending,
                expenses.signum() > 0 ? 1L : 0L,
                income.signum() > 0 ? 1L : 0L,
                highestCategory,
                categoryAmount,
                status,
                categoryExpenses,
                incomeSources,
                List.of()
        );
    }

    // ==========================================
    // HELPER: CREATE BUDGET SUMMARY
    // ==========================================

    private BudgetSummaryDto budget(
            Long id,
            String status
    ) {

        BigDecimal budgetAmount =
                new BigDecimal("10000");

        BigDecimal spentAmount = switch (status) {

            case "SAFE" ->
                    new BigDecimal("6000");

            case "WARNING" ->
                    new BigDecimal("8500");

            case "LIMIT_REACHED" ->
                    new BigDecimal("10000");

            case "EXCEEDED" ->
                    new BigDecimal("12000");

            default -> ZERO;
        };

        BigDecimal remainingAmount =
                budgetAmount.subtract(spentAmount);

        BigDecimal utilization =
                spentAmount
                        .multiply(
                                BigDecimal.valueOf(100)
                        )
                        .divide(
                                budgetAmount,
                                2,
                                RoundingMode.HALF_UP
                        );

        BigDecimal progressPercentage =
                utilization
                        .max(ZERO)
                        .min(BigDecimal.valueOf(100));

        return new BudgetSummaryDto(
                id,
                "Food",
                budgetAmount,
                spentAmount,
                remainingAmount,
                utilization,
                progressPercentage,
                status,
                MONTH,
                YEAR
        );
    }

    // ==========================================
    // HELPER: GENERATE FINANCIAL INSIGHTS
    // ==========================================

    private FinancialInsightsDto generate(
            AnalyticsDto current
    ) {

        return generate(
                current,
                analytics("0", "0"),
                List.of()
        );
    }

    private FinancialInsightsDto generate(
            AnalyticsDto current,
            AnalyticsDto previous,
            List<BudgetSummaryDto> budgets
    ) {

        YearMonth previousPeriod =
                PERIOD.minusMonths(1);

        doReturn(current)
                .when(analyticsService)
                .getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        doReturn(previous)
                .when(analyticsService)
                .getAnalytics(
                        user,
                        previousPeriod.getMonthValue(),
                        previousPeriod.getYear()
                );

        when(budgetService.getBudgetSummaries(
                user,
                MONTH,
                YEAR
        )).thenReturn(budgets);

        return financialInsightsService
                .getFinancialInsights(
                        user,
                        MONTH,
                        YEAR
                );
    }

    // ==========================================
    // HELPER: ASSERT FINANCIAL HEALTH SCORE
    // ==========================================

    private void assertHealthScore(
            FinancialInsightsDto result,
            int expectedScore,
            String expectedStatus,
            int savingsScore,
            int expenseScore,
            int budgetScore,
            int trendScore
    ) {

        FinancialHealthScoreDto health =
                result.healthScore();

        assertNotNull(health);

        assertAll(
                () -> assertEquals(
                        Integer.valueOf(expectedScore),
                        health.score()
                ),

                () -> assertEquals(
                        expectedStatus,
                        health.status()
                ),

                () -> assertEquals(
                        savingsScore,
                        health.savingsScore()
                ),

                () -> assertEquals(
                        expenseScore,
                        health.expenseScore()
                ),

                () -> assertEquals(
                        budgetScore,
                        health.budgetScore()
                ),

                () -> assertEquals(
                        trendScore,
                        health.trendScore()
                ),

                () -> assertNotNull(
                        health.description()
                )
        );

        assertTrue(
                health.score() >= 0
                        && health.score() <= 100
        );

        assertEquals(
                expectedScore,
                savingsScore
                        + expenseScore
                        + budgetScore
                        + trendScore
        );
    }

    // ==========================================
    // HELPER: ASSERT INSIGHT EXISTS
    // ==========================================

    private FinancialInsightDto assertInsight(
            FinancialInsightsDto result,
            String code,
            String severity
    ) {

        FinancialInsightDto insight =
                result.insights()
                        .stream()
                        .filter(item ->
                                code.equals(item.code())
                        )
                        .findFirst()
                        .orElseThrow(() ->
                                new AssertionError(
                                        "Missing insight: "
                                                + code
                                )
                        );

        assertEquals(
                severity,
                insight.severity()
        );

        assertNotNull(insight.category());

        assertNotNull(insight.title());

        assertNotNull(insight.message());

        assertNotNull(insight.recommendation());

        assertFalse(insight.title().isBlank());

        assertFalse(insight.message().isBlank());

        assertFalse(
                insight.recommendation().isBlank()
        );

        return insight;
    }

    // ==========================================
    // HELPER: ASSERT INSIGHT DOES NOT EXIST
    // ==========================================

    private void assertNoInsight(
            FinancialInsightsDto result,
            String code
    ) {

        assertFalse(
                result.insights()
                        .stream()
                        .anyMatch(item ->
                                code.equals(item.code())
                        ),
                "Unexpected insight: " + code
        );
    }

    // ==========================================
    // HELPER: SEVERITY PRIORITY
    // ==========================================

    private int severityPriority(
            String severity
    ) {

        return switch (severity) {

            case "CRITICAL" -> 0;

            case "WARNING" -> 1;

            case "SUCCESS" -> 2;

            case "INFO" -> 3;

            default -> 4;
        };
    }

    // ==========================================
    // HELPER: COUNT INSIGHTS
    // ==========================================

    private long countSeverity(
            FinancialInsightsDto result,
            String severity
    ) {

        return result.insights()
                .stream()
                .filter(item ->
                        severity.equals(
                                item.severity()
                        )
                )
                .count();
    }

    // ==========================================
    // HELPER: ASSERT BIGDECIMAL AMOUNT
    // ==========================================

    private void assertMoney(
            String expected,
            BigDecimal actual
    ) {

        assertNotNull(
                actual,
                "Financial amount must not be null"
        );

        BigDecimal expectedAmount =
                new BigDecimal(expected);

        assertEquals(
                0,
                expectedAmount.compareTo(actual),
                "Expected: " + expectedAmount
                        + ", Actual: " + actual
        );
    }
}