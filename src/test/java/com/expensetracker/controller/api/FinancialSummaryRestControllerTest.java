
package com.expensetracker.controller.api;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.dto.MonthlyTrendDto;
import com.expensetracker.entity.User;
import com.expensetracker.exception.GlobalApiExceptionHandler;
import com.expensetracker.service.AnalyticsService;
import com.expensetracker.service.BudgetService;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.IncomeService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Financial Summary REST API Tests")
class FinancialSummaryRestControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private ExpenseService expenseService;

    @Mock
    private IncomeService incomeService;

    @Mock
    private AnalyticsService analyticsService;

    @Mock
    private BudgetService budgetService;

    @InjectMocks
    private FinancialSummaryRestController
            financialSummaryRestController;

    private MockMvc mockMvc;

    private User user;

    private User anotherUser;

    private Principal principal;

    private AnalyticsDto monthlyAnalytics;

    private BudgetSummaryDto overallBudget;

    private BudgetSummaryDto foodBudget;

    private BudgetSummaryDto travelBudget;

    private BudgetSummaryDto shoppingBudget;

    private BudgetSummaryDto billsBudget;

    private static final String BASE_URL =
            "/api/v1/summary";

    private static final String TEST_EMAIL =
            "summary-api@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Summary API User";

    private static final int TEST_MONTH = 1;

    private static final int TEST_YEAR = 2098;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        user = createUser(
                1L,
                TEST_NAME,
                TEST_EMAIL
        );

        anotherUser = createUser(
                2L,
                "Another Summary User",
                "another-summary@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        monthlyAnalytics = createAnalytics();

        overallBudget = createBudgetSummary(
                101L,
                "Overall",
                "40000.00",
                "30000.00",
                "SAFE"
        );

        foodBudget = createBudgetSummary(
                102L,
                "Food",
                "14000.00",
                "12000.00",
                "WARNING"
        );

        travelBudget = createBudgetSummary(
                103L,
                "Travel",
                "8000.00",
                "8000.00",
                "LIMIT_REACHED"
        );

        shoppingBudget = createBudgetSummary(
                104L,
                "Shopping",
                "5000.00",
                "6000.00",
                "EXCEEDED"
        );

        billsBudget = createBudgetSummary(
                105L,
                "Bills",
                "6000.00",
                "4000.00",
                "SAFE"
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        financialSummaryRestController
                )
                .setControllerAdvice(
                        new GlobalApiExceptionHandler()
                )
                .build();
    }

    // ==========================================
    // TC-01: COMPLETE FINANCIAL SUMMARY
    // ==========================================

    @Test
    @DisplayName("TC-01: Get complete financial summary")
    void shouldGetCompleteFinancialSummary()
            throws Exception {

        mockCompleteSummary();

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$").isMap())

                .andExpect(jsonPath("$.userName")
                        .value(TEST_NAME))

                .andExpect(jsonPath("$.totalIncome")
                        .value(150000.00))

                .andExpect(jsonPath("$.totalExpenses")
                        .value(90000.00))

                .andExpect(jsonPath("$.netSavings")
                        .value(60000.00))

                .andExpect(jsonPath("$.totalTransactions")
                        .value(54))

                .andExpect(jsonPath("$.month")
                        .value(TEST_MONTH))

                .andExpect(jsonPath("$.year")
                        .value(TEST_YEAR))

                .andExpect(jsonPath("$.monthlyAnalytics")
                        .isMap())

                .andExpect(jsonPath("$.overallBudget")
                        .isMap())

                .andExpect(jsonPath("$.budgetAlertCount")
                        .value(3));

        verifyCompleteServiceDelegation(
                TEST_MONTH,
                TEST_YEAR
        );
    }

    // ==========================================
    // TC-02: JSON RESPONSE STRUCTURE
    // ==========================================

    @Test
    @DisplayName("TC-02: Verify financial summary JSON structure")
    void shouldReturnCorrectJsonStructure()
            throws Exception {

        mockCompleteSummary();

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.userName")
                        .isString())

                .andExpect(jsonPath("$.totalIncome")
                        .isNumber())

                .andExpect(jsonPath("$.totalExpenses")
                        .isNumber())

                .andExpect(jsonPath("$.netSavings")
                        .isNumber())

                .andExpect(jsonPath("$.savingsRate")
                        .isNumber())

                .andExpect(jsonPath("$.incomeCount")
                        .isNumber())

                .andExpect(jsonPath("$.expenseCount")
                        .isNumber())

                .andExpect(jsonPath("$.totalTransactions")
                        .isNumber())

                .andExpect(jsonPath("$.month")
                        .isNumber())

                .andExpect(jsonPath("$.year")
                        .isNumber())

                .andExpect(jsonPath("$.monthlyAnalytics")
                        .isMap())

                .andExpect(jsonPath("$.overallBudget")
                        .isMap())

                .andExpect(jsonPath("$.budgetAlertCount")
                        .isNumber())

                .andExpect(jsonPath("$.categoryExpenses")
                        .isMap())

                .andExpect(jsonPath("$.user")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.userId")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.email")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.role")
                        .doesNotHaveJsonPath());
    }

    // ==========================================
    // TC-03: LIFETIME FINANCIAL TOTALS
    // ==========================================

    @Test
    @DisplayName("TC-03: Distinguish lifetime and monthly totals")
    void shouldReturnLifetimeFinancialTotals()
            throws Exception {

        mockCompleteSummary();

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                // Lifetime financial totals.

                .andExpect(jsonPath("$.totalIncome")
                        .value(150000.00))

                .andExpect(jsonPath("$.totalExpenses")
                        .value(90000.00))

                .andExpect(jsonPath("$.netSavings")
                        .value(60000.00))

                // Selected month financial totals.

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.totalIncome"
                ).value(50000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.totalExpenses"
                ).value(30000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.netSavings"
                ).value(20000.00));

        verify(incomeService)
                .getTotalIncome(user);

        verify(expenseService)
                .getTotalExpenses(user);

        verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(incomeService, never())
                .getNetSavings(any(User.class));

        verify(incomeService, never())
                .getSavingsRate(any(User.class));
    }

    // ==========================================
    // TC-04: SAVINGS AND SAVINGS RATE
    // ==========================================

    @Test
    @DisplayName("TC-04: Calculate savings and savings rate correctly")
    void shouldCalculateSavingsAndSavingsRate()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getTotalIncome(user))
                .thenReturn(
                        money("150000.00"),
                        money("10000.00"),
                        money("0.00"),
                        money("0.00"),
                        money("300.00"),
                        money("32.00"),
                        money("10000.00")
                );

        when(expenseService.getTotalExpenses(user))
                .thenReturn(
                        money("90000.00"),
                        money("12000.00"),
                        money("5000.00"),
                        money("0.00"),
                        money("200.00"),
                        money("31.00"),
                        money("10000.00")
                );

        mockTransactionCounts(9L, 45L);

        mockMonthlyData();

        // Positive savings.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.netSavings")
                        .value(60000.00))

                .andExpect(jsonPath("$.savingsRate")
                        .value(40.00));

        // Financial deficit.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.netSavings")
                        .value(-2000.00))

                .andExpect(jsonPath("$.savingsRate")
                        .value(-20.00));

        // Zero income with expenses.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.netSavings")
                        .value(-5000.00))

                .andExpect(jsonPath("$.savingsRate")
                        .value(0));

        // No income and no expenses.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.netSavings")
                        .value(0))

                .andExpect(jsonPath("$.savingsRate")
                        .value(0));

        // Two-decimal rounding.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.netSavings")
                        .value(100.00))

                .andExpect(jsonPath("$.savingsRate")
                        .value(33.33));

        // HALF_UP rounding boundary:
        // 1 / 32 * 100 = 3.125 -> 3.13

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.netSavings")
                        .value(1.00))

                .andExpect(jsonPath("$.savingsRate")
                        .value(3.13));

        // Break-even financial position.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.netSavings")
                        .value(0))

                .andExpect(jsonPath("$.savingsRate")
                        .value(0));

        verify(incomeService, times(7))
                .getTotalIncome(user);

        verify(expenseService, times(7))
                .getTotalExpenses(user);

        verify(incomeService, never())
                .getNetSavings(any(User.class));

        verify(incomeService, never())
                .getSavingsRate(any(User.class));
    }

    // ==========================================
    // TC-05: TRANSACTION COUNTS
    // ==========================================

    @Test
    @DisplayName("TC-05: Calculate total transaction counts")
    void shouldCalculateTotalTransactionCounts()
            throws Exception {

        mockCurrentUser();

        mockLifetimeTotals(
                "150000.00",
                "90000.00"
        );

        mockMonthlyData();

        when(incomeService.getIncomeCount(user))
                .thenReturn(
                        9L,
                        0L,
                        5L,
                        0L,
                        3000000000L
                );

        when(expenseService.getExpenseCount(user))
                .thenReturn(
                        45L,
                        10L,
                        0L,
                        0L,
                        2000000000L
                );

        long[][] expectedCounts = {

                {9L, 45L, 54L},

                {0L, 10L, 10L},

                {5L, 0L, 5L},

                {0L, 0L, 0L},

                {
                        3000000000L,
                        2000000000L,
                        5000000000L
                }
        };

        for (long[] counts : expectedCounts) {

            mockMvc.perform(periodRequest())

                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.incomeCount")
                            .value(counts[0]))

                    .andExpect(jsonPath("$.expenseCount")
                            .value(counts[1]))

                    .andExpect(jsonPath("$.totalTransactions")
                            .value(counts[2]));
        }

        verify(incomeService, times(5))
                .getIncomeCount(user);

        verify(expenseService, times(5))
                .getExpenseCount(user);
    }

    // ==========================================
    // TC-06: MONTHLY ANALYTICS
    // ==========================================

    @Test
    @DisplayName("TC-06: Return selected month analytics")
    void shouldReturnMonthlyAnalytics()
            throws Exception {

        mockCompleteSummary();

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.totalIncome"
                ).value(50000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.totalExpenses"
                ).value(30000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.netSavings"
                ).value(20000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.savingsRate"
                ).value(40.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.averageDailySpending"
                ).value(967.74))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.expenseCount"
                ).value(15))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.incomeCount"
                ).value(3))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.highestSpendingCategory"
                ).value("Food"))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.highestCategoryAmount"
                ).value(12000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.financialStatus"
                ).value("HEALTHY"))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.incomeSources.Salary"
                ).value(40000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.monthlyTrends.length()"
                ).value(6))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.monthlyTrends[0].month"
                ).value("Aug 2097"))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.monthlyTrends[5].month"
                ).value("Jan 2098"));

        verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-07: OVERALL BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-07: Return correct overall budget")
    void shouldReturnOverallBudget()
            throws Exception {

        mockCurrentUser();

        mockLifetimeTotals(
                "150000.00",
                "90000.00"
        );

        mockTransactionCounts(9L, 45L);

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(monthlyAnalytics);

        // Overall budget deliberately placed
        // after a category budget.

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(
                List.of(
                        foodBudget,
                        overallBudget,
                        travelBudget
                )
        );

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.overallBudget.id")
                        .value(101))

                .andExpect(jsonPath("$.overallBudget.category")
                        .value("Overall"))

                .andExpect(jsonPath(
                        "$.overallBudget.budgetAmount"
                ).value(40000.00))

                .andExpect(jsonPath(
                        "$.overallBudget.spentAmount"
                ).value(30000.00))

                .andExpect(jsonPath(
                        "$.overallBudget.remainingAmount"
                ).value(10000.00))

                .andExpect(jsonPath(
                        "$.overallBudget.utilization"
                ).value(75.00))

                .andExpect(jsonPath(
                        "$.overallBudget.progressPercentage"
                ).value(75.00))

                .andExpect(jsonPath("$.overallBudget.status")
                        .value("SAFE"))

                .andExpect(jsonPath("$.overallBudget.month")
                        .value(TEST_MONTH))

                .andExpect(jsonPath("$.overallBudget.year")
                        .value(TEST_YEAR))

                .andExpect(jsonPath("$.overallBudget.user")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.overallBudget.userId")
                        .doesNotHaveJsonPath());

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(budgetService);
    }

    // ==========================================
    // TC-08: BUDGET ALERT COUNT
    // ==========================================

    @Test
    @DisplayName("TC-08: Count actionable budget alerts")
    void shouldCalculateBudgetAlertCount()
            throws Exception {

        mockCurrentUser();

        mockLifetimeTotals(
                "150000.00",
                "90000.00"
        );

        mockTransactionCounts(9L, 45L);

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(monthlyAnalytics);

        BudgetSummaryDto warningOverall =
                createBudgetSummary(
                        106L,
                        "Overall",
                        "35000.00",
                        "30000.00",
                        "WARNING"
                );

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(

                allBudgets(),

                List.of(
                        overallBudget,
                        billsBudget
                ),

                List.of(foodBudget),

                List.of(travelBudget),

                List.of(shoppingBudget),

                List.of(
                        warningOverall,
                        foodBudget,
                        travelBudget,
                        shoppingBudget
                ),

                List.of()
        );

        int[] expectedAlerts = {
                3, 0, 1, 1, 1, 4, 0
        };

        for (int alertCount : expectedAlerts) {

            mockMvc.perform(periodRequest())

                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.budgetAlertCount")
                            .value(alertCount));
        }

        verify(budgetService, times(7))
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(budgetService);
    }

    // ==========================================
    // TC-09: CATEGORY-WISE EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-09: Return monthly category expense breakdown")
    void shouldReturnCategoryWiseExpenses()
            throws Exception {

        mockCompleteSummary();

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.categoryExpenses")
                        .isMap())

                .andExpect(jsonPath("$.categoryExpenses.Food")
                        .value(12000.00))

                .andExpect(jsonPath("$.categoryExpenses.Travel")
                        .value(8000.00))

                .andExpect(jsonPath("$.categoryExpenses.Shopping")
                        .value(6000.00))

                .andExpect(jsonPath("$.categoryExpenses.Bills")
                        .value(4000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.categoryExpenses.Food"
                ).value(12000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.categoryExpenses.Travel"
                ).value(8000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.categoryExpenses.Shopping"
                ).value(6000.00))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.categoryExpenses.Bills"
                ).value(4000.00));

        // Category expenses come from monthly
        // analytics, not lifetime expense totals.

        verify(expenseService, never())
                .getCategoryWiseExpenses(
                        any(User.class)
                );

        verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-10: DEFAULT REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-10: Default to current month and year")
    void shouldUseDefaultReportingPeriod()
            throws Exception {

        mockAnyPeriodSummary();

        YearMonth before = YearMonth.now();

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.month")
                        .isNumber())

                .andExpect(jsonPath("$.year")
                        .isNumber());

        YearMonth after = YearMonth.now();

        ArgumentCaptor<Integer> monthCaptor =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> yearCaptor =
                ArgumentCaptor.forClass(Integer.class);

        verify(analyticsService)
                .getAnalytics(
                        eq(user),
                        monthCaptor.capture(),
                        yearCaptor.capture()
                );

        YearMonth actual = YearMonth.of(
                yearCaptor.getValue(),
                monthCaptor.getValue()
        );

        assertTrue(
                actual.equals(before)
                        || actual.equals(after)
        );

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        actual.getMonthValue(),
                        actual.getYear()
                );
    }

    // ==========================================
    // TC-11: CUSTOM AND PARTIAL PERIODS
    // ==========================================

    @Test
    @DisplayName("TC-11: Support custom and partial reporting periods")
    void shouldSupportCustomReportingPeriods()
            throws Exception {

        mockAnyPeriodSummary();

        // Custom reporting period.

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "6")
                                .param("year", "2097")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.month")
                        .value(6))

                .andExpect(jsonPath("$.year")
                        .value(2097));

        // Minimum allowed period.

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "1")
                                .param("year", "2000")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.month")
                        .value(1))

                .andExpect(jsonPath("$.year")
                        .value(2000));

        // Maximum allowed period.

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "12")
                                .param("year", "2100")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.month")
                        .value(12))

                .andExpect(jsonPath("$.year")
                        .value(2100));

        YearMonth before = YearMonth.now();

        // Only month provided.

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "3")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.month")
                        .value(3));

        // Only year provided.

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("year", "2096")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.year")
                        .value(2096));

        YearMonth after = YearMonth.now();

        ArgumentCaptor<Integer> analyticsMonths =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> analyticsYears =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> budgetMonths =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> budgetYears =
                ArgumentCaptor.forClass(Integer.class);

        verify(analyticsService, times(5))
                .getAnalytics(
                        eq(user),
                        analyticsMonths.capture(),
                        analyticsYears.capture()
                );

        verify(budgetService, times(5))
                .getBudgetSummaries(
                        eq(user),
                        budgetMonths.capture(),
                        budgetYears.capture()
                );

        List<Integer> months =
                analyticsMonths.getAllValues();

        List<Integer> years =
                analyticsYears.getAllValues();

        assertEquals(
                List.of(6, 1, 12, 3),
                months.subList(0, 4)
        );

        assertEquals(
                List.of(2097, 2000, 2100),
                years.subList(0, 3)
        );

        int defaultYear = years.get(3);

        assertTrue(
                defaultYear == before.getYear()
                        || defaultYear == after.getYear()
        );

        int defaultMonth = months.get(4);

        assertTrue(
                defaultMonth == before.getMonthValue()
                        || defaultMonth == after.getMonthValue()
        );

        assertEquals(
                2096,
                years.get(4).intValue()
        );

        // Both services must receive
        // identical reporting periods.

        assertEquals(
                months,
                budgetMonths.getAllValues()
        );

        assertEquals(
                years,
                budgetYears.getAllValues()
        );
    }

    // ==========================================
    // TC-12: INVALID REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-12: Reject invalid month and year")
    void shouldRejectInvalidReportingPeriod()
            throws Exception {

        mockCurrentUser();

        for (String month :
                List.of("0", "-1", "13")) {

            expectApiError(

                    mockMvc.perform(
                            get(BASE_URL)
                                    .principal(principal)
                                    .param("month", month)
                                    .param("year", "2098")
                    ),

                    400

            ).andExpect(jsonPath("$.message")
                    .value(
                            "Month must be between 1 and 12"
                    ));
        }

        for (String year :
                List.of("1999", "2101", "-1")) {

            expectApiError(

                    mockMvc.perform(
                            get(BASE_URL)
                                    .principal(principal)
                                    .param("month", "1")
                                    .param("year", year)
                    ),

                    400

            ).andExpect(jsonPath("$.message")
                    .value(
                            "Year must be between 2000 and 2100"
                    ));
        }

        // Invalid numeric conversion.

        expectApiError(

                mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "invalid")
                                .param("year", "2098")
                ),

                400

        ).andExpect(jsonPath("$.message")
                .value(
                        "Invalid value for parameter: month"
                ));

        expectApiError(

                mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "1")
                                .param("year", "invalid")
                ),

                400

        ).andExpect(jsonPath("$.message")
                .value(
                        "Invalid value for parameter: year"
                ));

        // User lookup happens before semantic
        // month/year validation. Type conversion
        // errors happen before controller execution.

        verify(userService, times(6))
                .findByEmail(TEST_EMAIL);

        verifyNoInteractions(
                incomeService,
                expenseService,
                analyticsService,
                budgetService
        );
    }

    // ==========================================
    // TC-13: EMPTY DATA AND MISSING BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-13: Handle empty data and absent overall budget")
    void shouldHandleEmptyFinancialSummary()
            throws Exception {

        mockCurrentUser();

        mockLifetimeTotals(
                "0.00",
                "0.00"
        );

        mockTransactionCounts(0L, 0L);

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(createEmptyAnalytics());

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(
                List.of(),
                List.of(foodBudget)
        );

        // Completely empty financial summary.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.userName")
                        .value(TEST_NAME))

                .andExpect(jsonPath("$.totalIncome")
                        .value(0))

                .andExpect(jsonPath("$.totalExpenses")
                        .value(0))

                .andExpect(jsonPath("$.netSavings")
                        .value(0))

                .andExpect(jsonPath("$.savingsRate")
                        .value(0))

                .andExpect(jsonPath("$.incomeCount")
                        .value(0))

                .andExpect(jsonPath("$.expenseCount")
                        .value(0))

                .andExpect(jsonPath("$.totalTransactions")
                        .value(0))

                .andExpect(jsonPath("$.overallBudget")
                        .doesNotExist())

                .andExpect(jsonPath("$.budgetAlertCount")
                        .value(0))

                .andExpect(jsonPath("$.categoryExpenses")
                        .isEmpty())

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.financialStatus"
                ).value("NO_DATA"))

                .andExpect(jsonPath(
                        "$.monthlyAnalytics.monthlyTrends.length()"
                ).value(6));

        // Category budget exists but
        // no Overall budget is configured.
        // This is an independent mock scenario.

        mockMvc.perform(periodRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.overallBudget")
                        .doesNotExist())

                .andExpect(jsonPath("$.budgetAlertCount")
                        .value(1));

        verify(budgetService, times(2))
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-14: SERVICE EXCEPTION HANDLING
    // ==========================================

    @Test
    @DisplayName("TC-14: Handle service exceptions safely")
    void shouldHandleServiceExceptions()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getTotalIncome(user))

                .thenThrow(
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Invalid financial summary request"
                        )
                )

                .thenThrow(
                        new IllegalArgumentException(
                                "Invalid financial arguments"
                        )
                )

                .thenThrow(
                        new IllegalStateException(
                                "INTERNAL_TEST_DATABASE_DETAILS"
                        )
                )

                .thenThrow(
                        new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "INTERNAL_TEST_SERVICE_DETAILS"
                        )
                )

                .thenReturn(
                        money("150000.00")
                );

        // ResponseStatusException.

        expectApiError(
                mockMvc.perform(periodRequest()),
                400
        ).andExpect(jsonPath("$.message")
                .value(
                        "Invalid financial summary request"
                ));

        // IllegalArgumentException.

        expectApiError(
                mockMvc.perform(periodRequest()),
                400
        );

        // Unexpected internal error.

        String internalError = expectApiError(
                mockMvc.perform(periodRequest()),
                500
        ).andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                internalError.contains(
                        "INTERNAL_TEST_DATABASE_DETAILS"
                )
        );

        // Service unavailable.

        String unavailableError = expectApiError(
                mockMvc.perform(periodRequest()),
                503
        ).andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                unavailableError.contains(
                        "INTERNAL_TEST_SERVICE_DETAILS"
                )
        );

        // Remaining services must not run
        // when the initial income lookup fails.

        verifyNoInteractions(
                expenseService,
                analyticsService,
                budgetService
        );

        // Test failure during monthly analytics.

        when(expenseService.getTotalExpenses(user))
                .thenReturn(money("90000.00"));

        mockTransactionCounts(9L, 45L);

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenThrow(
                new IllegalStateException(
                        "INTERNAL_ANALYTICS_DETAILS"
                )
        ).thenReturn(monthlyAnalytics);

        String analyticsError = expectApiError(
                mockMvc.perform(periodRequest()),
                500
        ).andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                analyticsError.contains(
                        "INTERNAL_ANALYTICS_DETAILS"
                )
        );

        verifyNoInteractions(budgetService);

        // Test failure during budget retrieval.

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenThrow(
                new IllegalStateException(
                        "INTERNAL_BUDGET_DETAILS"
                )
        );

        String budgetError = expectApiError(
                mockMvc.perform(periodRequest()),
                500
        ).andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                budgetError.contains(
                        "INTERNAL_BUDGET_DETAILS"
                )
        );

        verify(incomeService, times(6))
                .getTotalIncome(user);

        verify(expenseService, times(2))
                .getTotalExpenses(user);

        verify(analyticsService, times(2))
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-15: AUTHENTICATED USER PROTECTION
    // ==========================================

    @Test
    @DisplayName("TC-15: Protect authenticated financial summary identity")
    void shouldProtectUserSpecificFinancialSummary()
            throws Exception {

        mockCompleteSummary();

        mockMvc.perform(
                        maliciousRequest(
                                periodRequest()
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.userName")
                        .value(TEST_NAME))

                .andExpect(jsonPath("$.totalIncome")
                        .value(150000.00))

                .andExpect(jsonPath("$.totalExpenses")
                        .value(90000.00))

                .andExpect(jsonPath("$.netSavings")
                        .value(60000.00))

                .andExpect(jsonPath("$.totalTransactions")
                        .value(54))

                .andExpect(jsonPath("$.budgetAlertCount")
                        .value(3))

                .andExpect(jsonPath("$.userId")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath());

        verifyCompleteServiceDelegation(
                TEST_MONTH,
                TEST_YEAR
        );

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

        verify(incomeService, never())
                .getTotalIncome(anotherUser);

        verify(incomeService, never())
                .getIncomeCount(anotherUser);

        verify(expenseService, never())
                .getTotalExpenses(anotherUser);

        verify(expenseService, never())
                .getExpenseCount(anotherUser);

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
    }

    // ==========================================
    // HELPER: MOCK CURRENT USER
    // ==========================================

    private void mockCurrentUser() {

        when(userService.findByEmail(TEST_EMAIL))
                .thenReturn(user);
    }

    // ==========================================
    // HELPER: MOCK LIFETIME TOTALS
    // ==========================================

    private void mockLifetimeTotals(
            String income,
            String expenses
    ) {

        when(incomeService.getTotalIncome(user))
                .thenReturn(money(income));

        when(expenseService.getTotalExpenses(user))
                .thenReturn(money(expenses));
    }

    // ==========================================
    // HELPER: MOCK TRANSACTION COUNTS
    // ==========================================

    private void mockTransactionCounts(
            long incomeCount,
            long expenseCount
    ) {

        when(incomeService.getIncomeCount(user))
                .thenReturn(incomeCount);

        when(expenseService.getExpenseCount(user))
                .thenReturn(expenseCount);
    }

    // ==========================================
    // HELPER: MOCK MONTHLY DATA
    // ==========================================

    private void mockMonthlyData() {

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(monthlyAnalytics);

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(allBudgets());
    }

    // ==========================================
    // HELPER: MOCK COMPLETE SUMMARY
    // ==========================================

    private void mockCompleteSummary() {

        mockCurrentUser();

        mockLifetimeTotals(
                "150000.00",
                "90000.00"
        );

        mockTransactionCounts(
                9L,
                45L
        );

        mockMonthlyData();
    }

    // ==========================================
    // HELPER: MOCK ANY REPORTING PERIOD
    // ==========================================

    private void mockAnyPeriodSummary() {

        mockCurrentUser();

        mockLifetimeTotals(
                "150000.00",
                "90000.00"
        );

        mockTransactionCounts(
                9L,
                45L
        );

        when(analyticsService.getAnalytics(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(monthlyAnalytics);

        when(budgetService.getBudgetSummaries(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(List.of());
    }

    // ==========================================
    // HELPER: VERIFY SERVICE DELEGATION
    // ==========================================

    private void verifyCompleteServiceDelegation(
            int month,
            int year
    ) {

        InOrder order = inOrder(
                userService,
                incomeService,
                expenseService,
                analyticsService,
                budgetService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(incomeService)
                .getTotalIncome(user);

        order.verify(expenseService)
                .getTotalExpenses(user);

        order.verify(incomeService)
                .getIncomeCount(user);

        order.verify(expenseService)
                .getExpenseCount(user);

        order.verify(analyticsService)
                .getAnalytics(
                        user,
                        month,
                        year
                );

        order.verify(budgetService)
                .getBudgetSummaries(
                        user,
                        month,
                        year
                );

        verifyNoMoreInteractions(
                userService,
                incomeService,
                expenseService,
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

        result.setPassword(
                "test-encoded-password"
        );

        result.setRole("ROLE_USER");

        return result;
    }

    // ==========================================
    // HELPER: CREATE ANALYTICS FIXTURE
    // ==========================================

    private AnalyticsDto createAnalytics() {

        return new AnalyticsDto(

                money("50000.00"),

                money("30000.00"),

                money("20000.00"),

                money("40.00"),

                money("967.74"),

                15L,

                3L,

                "Food",

                money("12000.00"),

                "HEALTHY",

                Map.of(
                        "Food", money("12000.00"),
                        "Travel", money("8000.00"),
                        "Shopping", money("6000.00"),
                        "Bills", money("4000.00")
                ),

                Map.of(
                        "Salary", money("40000.00"),
                        "Freelancing", money("8000.00"),
                        "Investment", money("2000.00")
                ),

                createMonthlyTrends(false)
        );
    }

    // ==========================================
    // HELPER: EMPTY ANALYTICS FIXTURE
    // ==========================================

    private AnalyticsDto createEmptyAnalytics() {

        return new AnalyticsDto(

                BigDecimal.ZERO,

                BigDecimal.ZERO,

                BigDecimal.ZERO,

                BigDecimal.ZERO,

                BigDecimal.ZERO,

                0L,

                0L,

                "No Data",

                BigDecimal.ZERO,

                "NO_DATA",

                Map.of(),

                Map.of(),

                createMonthlyTrends(true)
        );
    }

    // ==========================================
    // HELPER: MONTHLY TREND FIXTURES
    // ==========================================

    private List<MonthlyTrendDto> createMonthlyTrends(
            boolean empty
    ) {

        YearMonth selectedPeriod =
                YearMonth.of(
                        TEST_YEAR,
                        TEST_MONTH
                );

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "MMM yyyy",
                        Locale.ENGLISH
                );

        return IntStream.range(0, 6)

                .mapToObj(i -> {

                    YearMonth period =
                            selectedPeriod.minusMonths(
                                    5L - i
                            );

                    BigDecimal income = empty

                            ? BigDecimal.ZERO

                            : BigDecimal.valueOf(
                                    40000L + i * 2000L
                            );

                    BigDecimal expenses = empty

                            ? BigDecimal.ZERO

                            : BigDecimal.valueOf(
                                    25000L + i * 1000L
                            );

                    return new MonthlyTrendDto(

                            period.format(formatter),

                            income,

                            expenses,

                            income.subtract(expenses)
                    );
                })

                .toList();
    }

    // ==========================================
    // HELPER: CREATE BUDGET SUMMARY
    // ==========================================

    private BudgetSummaryDto createBudgetSummary(
            Long id,
            String category,
            String amount,
            String spentAmount,
            String status
    ) {

        BigDecimal budget =
                money(amount);

        BigDecimal spent =
                money(spentAmount);

        BigDecimal remaining =
                budget.subtract(spent);

        BigDecimal utilization =
                spent.multiply(
                        BigDecimal.valueOf(100)
                ).divide(
                        budget,
                        2,
                        RoundingMode.HALF_UP
                );

        BigDecimal progress =
                utilization.min(
                        BigDecimal.valueOf(100)
                ).max(BigDecimal.ZERO);

        return new BudgetSummaryDto(

                id,

                category,

                budget,

                spent,

                remaining,

                utilization,

                progress,

                status,

                TEST_MONTH,

                TEST_YEAR
        );
    }

    // ==========================================
    // HELPER: ALL BUDGET FIXTURES
    // ==========================================

    private List<BudgetSummaryDto> allBudgets() {

        return List.of(

                overallBudget,

                foodBudget,

                travelBudget,

                shoppingBudget,

                billsBudget
        );
    }

    // ==========================================
    // HELPER: MONEY VALUE
    // ==========================================

    private BigDecimal money(String amount) {

        return new BigDecimal(amount);
    }

    // ==========================================
    // HELPER: PERIOD REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder
            periodRequest() {

        return get(BASE_URL)

                .principal(principal)

                .param(
                        "month",
                        String.valueOf(TEST_MONTH)
                )

                .param(
                        "year",
                        String.valueOf(TEST_YEAR)
                )

                .accept(MediaType.APPLICATION_JSON);
    }

    // ==========================================
    // HELPER: MALICIOUS QUERY PARAMETERS
    // ==========================================

    private MockHttpServletRequestBuilder maliciousRequest(
            MockHttpServletRequestBuilder request
    ) {

        return request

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

                .param("user.role", "ROLE_ADMIN");
    }

    // ==========================================
    // HELPER: ASSERT STRUCTURED API ERROR
    // ==========================================

    private ResultActions expectApiError(
            ResultActions result,
            int expectedStatus
    ) throws Exception {

        return result

                .andExpect(status()
                        .is(expectedStatus))

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$.timestamp")
                        .exists())

                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))

                .andExpect(jsonPath("$.error")
                        .isString())

                .andExpect(jsonPath("$.message")
                        .isString())

                .andExpect(jsonPath("$.path")
                        .value(BASE_URL))

                .andExpect(jsonPath("$.validationErrors")
                        .isMap());
    }
}
