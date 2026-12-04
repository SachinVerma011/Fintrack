
package com.expensetracker.controller;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.dto.MonthlyTrendDto;

import com.expensetracker.entity.User;

import com.expensetracker.service.AnalyticsService;
import com.expensetracker.service.BudgetService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.security.Principal;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Analytics Controller Tests")
class AnalyticsControllerTest {

    @Mock
    private AnalyticsService analyticsService;

    @Mock
    private UserService userService;

    @Mock
    private BudgetService budgetService;

    @InjectMocks
    private AnalyticsController analyticsController;

    private MockMvc mockMvc;

    private LocalValidatorFactoryBean validator;

    private User user;
    private User anotherUser;

    private Principal principal;

    private static final String TEST_EMAIL =
            "analytics-test@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Analytics User";

    private static final int TEST_MONTH = 1;

    private static final int TEST_YEAR = 2098;

    private static final YearMonth TEST_PERIOD =
            YearMonth.of(TEST_YEAR, TEST_MONTH);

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
                "Another Analytics User",
                "another-analytics@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        validator = new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        InternalResourceViewResolver viewResolver =
                new InternalResourceViewResolver();

        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(analyticsController)
                .setValidator(validator)
                .setViewResolvers(viewResolver)
                .build();
    }

    @AfterEach
    void tearDown() {

        if (validator != null) {
            validator.close();
        }
    }

    // ==========================================
    // TC-01: ANALYTICS DASHBOARD RESPONSE
    // ==========================================

    @Test
    @DisplayName("TC-01: Display analytics dashboard successfully")
    void shouldDisplayAnalyticsDashboard()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(
                        "userName",
                        "analytics",
                        "overallBudget",
                        "categoryBudgets",
                        "selectedMonth",
                        "selectedYear",
                        "monthLabel",
                        "trendLabels",
                        "incomeTrend",
                        "expenseTrend",
                        "savingsTrend",
                        "expenseLabels",
                        "expenseValues",
                        "incomeLabels",
                        "incomeValues"
                ));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(analyticsService)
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
    // TC-02: CORRECT ANALYTICS VIEW
    // ==========================================

    @Test
    @DisplayName("TC-02: Return correct analytics dashboard view")
    void shouldReturnAnalyticsView()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(view().name("analytics"))
                .andExpect(forwardedUrl(
                        "/templates/analytics.html"
                ));
    }

    // ==========================================
    // TC-03: AUTHENTICATED USER NAME
    // ==========================================

    @Test
    @DisplayName("TC-03: Display authenticated user name")
    void shouldDisplayAuthenticatedUserName()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "userName",
                        TEST_NAME
                ));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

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
    // TC-04: DEFAULT CURRENT PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-04: Select current month and year by default")
    void shouldSelectCurrentPeriod()
            throws Exception {

        YearMonth beforeRequest = YearMonth.now();

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                eq(user),
                anyInt(),
                anyInt()
        )).thenAnswer(invocation -> {

            int month = invocation.getArgument(1);

            int year = invocation.getArgument(2);

            return createEmptyAnalytics(
                    YearMonth.of(year, month)
            );
        });

        when(budgetService.getBudgetSummaries(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(List.of());

        MvcResult result = mockMvc.perform(
                        get("/analytics")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("analytics"))
                .andReturn();

        Integer selectedMonth = assertInstanceOf(
                Integer.class,
                getModelAttribute(
                        result,
                        "selectedMonth"
                )
        );

        Integer selectedYear = assertInstanceOf(
                Integer.class,
                getModelAttribute(
                        result,
                        "selectedYear"
                )
        );

        YearMonth selectedPeriod = YearMonth.of(
                selectedYear,
                selectedMonth
        );

        assertTrue(
                selectedPeriod.equals(beforeRequest)
                ||
                selectedPeriod.equals(YearMonth.now())
        );

        String expectedLabel = selectedPeriod.format(
                DateTimeFormatter.ofPattern(
                        "MMMM yyyy",
                        Locale.ENGLISH
                )
        );

        assertEquals(
                expectedLabel,
                getModelAttribute(
                        result,
                        "monthLabel"
                )
        );

        verify(analyticsService)
                .getAnalytics(
                        user,
                        selectedMonth,
                        selectedYear
                );

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        selectedMonth,
                        selectedYear
                );
    }

    // ==========================================
    // TC-05: CUSTOM MONTH AND YEAR
    // ==========================================

    @Test
    @DisplayName("TC-05: Display analytics for selected period")
    void shouldDisplaySelectedPeriod()
            throws Exception {

        mockCurrentUser();

        YearMonth selectedPeriod =
                YearMonth.of(2097, 6);

        AnalyticsDto analytics =
                createEmptyAnalytics(selectedPeriod);

        when(analyticsService.getAnalytics(
                user,
                6,
                2097
        )).thenReturn(analytics);

        when(budgetService.getBudgetSummaries(
                user,
                6,
                2097
        )).thenReturn(List.of());

        mockMvc.perform(
                        get("/analytics")
                                .principal(principal)
                                .param("month", "6")
                                .param("year", "2097")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("analytics"))
                .andExpect(model().attribute(
                        "selectedMonth",
                        6
                ))
                .andExpect(model().attribute(
                        "selectedYear",
                        2097
                ))
                .andExpect(model().attribute(
                        "monthLabel",
                        "June 2097"
                ))
                .andExpect(model().attribute(
                        "analytics",
                        analytics
                ))
                .andExpect(model().attribute(
                        "trendLabels",
                        List.of(
                                "Jan 2097",
                                "Feb 2097",
                                "Mar 2097",
                                "Apr 2097",
                                "May 2097",
                                "Jun 2097"
                        )
                ));

        verify(analyticsService)
                .getAnalytics(user, 6, 2097);

        verify(budgetService)
                .getBudgetSummaries(user, 6, 2097);

        verifyNoMoreInteractions(
                analyticsService,
                budgetService
        );
    }

    // ==========================================
    // TC-06: INVALID MONTH
    // ==========================================

    @Test
    @DisplayName("TC-06: Reject invalid analytics month")
    void shouldRejectInvalidMonth()
            throws Exception {

        mockCurrentUser();

        for (String invalidMonth :
                List.of("0", "13", "-1")) {

            mockMvc.perform(
                            get("/analytics")
                                    .principal(principal)
                                    .param(
                                            "month",
                                            invalidMonth
                                    )
                                    .param("year", "2098")
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(result -> {

                        ResponseStatusException exception =
                                assertInstanceOf(
                                        ResponseStatusException.class,
                                        result.getResolvedException()
                                );

                        assertEquals(
                                "Invalid month or year",
                                exception.getReason()
                        );
                    });
        }

        // Non-numeric month.

        mockMvc.perform(
                        get("/analytics")
                                .principal(principal)
                                .param("month", "invalid")
                                .param("year", "2098")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(
                analyticsService,
                budgetService
        );
    }

    // ==========================================
    // TC-07: INVALID YEAR
    // ==========================================

    @Test
    @DisplayName("TC-07: Reject invalid analytics year")
    void shouldRejectInvalidYear()
            throws Exception {

        mockCurrentUser();

        for (String invalidYear :
                List.of("1999", "2101", "-1")) {

            mockMvc.perform(
                            get("/analytics")
                                    .principal(principal)
                                    .param("month", "1")
                                    .param(
                                            "year",
                                            invalidYear
                                    )
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(result -> {

                        ResponseStatusException exception =
                                assertInstanceOf(
                                        ResponseStatusException.class,
                                        result.getResolvedException()
                                );

                        assertEquals(
                                "Invalid month or year",
                                exception.getReason()
                        );
                    });
        }

        // Non-numeric year.

        mockMvc.perform(
                        get("/analytics")
                                .principal(principal)
                                .param("month", "1")
                                .param("year", "invalid")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(
                analyticsService,
                budgetService
        );
    }

    // ==========================================
    // TC-08: FINANCIAL ANALYTICS MODEL
    // ==========================================

    @Test
    @DisplayName("TC-08: Display complete financial analytics")
    void shouldDisplayFinancialAnalytics()
            throws Exception {

        AnalyticsDto expected =
                createSampleAnalytics();

        mockDashboardData(
                expected,
                createSampleBudgets()
        );

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "analytics",
                        expected
                ))
                .andExpect(result -> {

                    AnalyticsDto analytics =
                            assertInstanceOf(
                                    AnalyticsDto.class,
                                    getModelAttribute(
                                            result,
                                            "analytics"
                                    )
                            );

                    assertAll(

                            () -> assertMoney(
                                    "50000.00",
                                    analytics.totalIncome()
                            ),

                            () -> assertMoney(
                                    "30000.00",
                                    analytics.totalExpenses()
                            ),

                            () -> assertMoney(
                                    "20000.00",
                                    analytics.netSavings()
                            ),

                            () -> assertMoney(
                                    "40.00",
                                    analytics.savingsRate()
                            ),

                            () -> assertMoney(
                                    "967.74",
                                    analytics.averageDailySpending()
                            ),

                            () -> assertEquals(
                                    12L,
                                    analytics.expenseCount()
                            ),

                            () -> assertEquals(
                                    2L,
                                    analytics.incomeCount()
                            ),

                            () -> assertEquals(
                                    "Food",
                                    analytics.highestSpendingCategory()
                            ),

                            () -> assertMoney(
                                    "12000.00",
                                    analytics.highestCategoryAmount()
                            ),

                            () -> assertEquals(
                                    "HEALTHY",
                                    analytics.financialStatus()
                            )
                    );
                });
    }

    // ==========================================
    // TC-09: OVERALL AND CATEGORY BUDGETS
    // ==========================================

    @Test
    @DisplayName("TC-09: Separate overall and category budget analytics")
    void shouldDisplayBudgetAnalytics()
            throws Exception {

        List<BudgetSummaryDto> budgets =
                createSampleBudgets();

        mockDashboardData(
                createSampleAnalytics(),
                budgets
        );

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "overallBudget",
                        budgets.get(0)
                ))
                .andExpect(model().attribute(
                        "categoryBudgets",
                        budgets.subList(
                                1,
                                budgets.size()
                        )
                ))
                .andExpect(result -> {

                    BudgetSummaryDto overall =
                            assertInstanceOf(
                                    BudgetSummaryDto.class,
                                    getModelAttribute(
                                            result,
                                            "overallBudget"
                                    )
                            );

                    assertEquals(
                            "Overall",
                            overall.category()
                    );

                    assertMoney(
                            "35000.00",
                            overall.budgetAmount()
                    );

                    assertMoney(
                            "30000.00",
                            overall.spentAmount()
                    );

                    assertMoney(
                            "5000.00",
                            overall.remainingAmount()
                    );

                    assertEquals(
                            "WARNING",
                            overall.status()
                    );

                    List<?> categories =
                            assertInstanceOf(
                                    List.class,
                                    getModelAttribute(
                                            result,
                                            "categoryBudgets"
                                    )
                            );

                    assertEquals(
                            3,
                            categories.size()
                    );

                    List<String> categoryNames =
                            categories.stream()
                                    .map(item ->
                                            assertInstanceOf(
                                                    BudgetSummaryDto.class,
                                                    item
                                            ).category()
                                    )
                                    .toList();

                    assertEquals(
                            List.of(
                                    "Food",
                                    "Travel",
                                    "Bills"
                            ),
                            categoryNames
                    );

                    assertFalse(
                            categoryNames.contains(
                                    "Overall"
                            )
                    );
                });

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-10: SIX-MONTH TREND LABELS
    // ==========================================

    @Test
    @DisplayName("TC-10: Generate six-month chart labels in correct order")
    void shouldGenerateSixMonthTrendLabels()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "trendLabels",
                        List.of(
                                "Aug 2097",
                                "Sep 2097",
                                "Oct 2097",
                                "Nov 2097",
                                "Dec 2097",
                                "Jan 2098"
                        )
                ))
                .andExpect(result -> {

                    List<?> labels = assertInstanceOf(
                            List.class,
                            getModelAttribute(
                                    result,
                                    "trendLabels"
                            )
                    );

                    assertEquals(
                            6,
                            labels.size()
                    );

                    assertEquals(
                            "Aug 2097",
                            labels.getFirst()
                    );

                    assertEquals(
                            "Jan 2098",
                            labels.getLast()
                    );
                });
    }

    // ==========================================
    // TC-11: FINANCIAL TREND CHART DATA
    // ==========================================

    @Test
    @DisplayName("TC-11: Generate income, expense and savings chart values")
    void shouldGenerateFinancialTrendValues()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "incomeTrend",
                        moneyList(
                                "35000",
                                "40000",
                                "42000",
                                "45000",
                                "48000",
                                "50000"
                        )
                ))
                .andExpect(model().attribute(
                        "expenseTrend",
                        moneyList(
                                "25000",
                                "28000",
                                "30000",
                                "29000",
                                "32000",
                                "30000"
                        )
                ))
                .andExpect(model().attribute(
                        "savingsTrend",
                        moneyList(
                                "10000",
                                "12000",
                                "12000",
                                "16000",
                                "16000",
                                "20000"
                        )
                ))
                .andExpect(result -> {

                    List<?> incomes =
                            assertInstanceOf(
                                    List.class,
                                    getModelAttribute(
                                            result,
                                            "incomeTrend"
                                    )
                            );

                    List<?> expenses =
                            assertInstanceOf(
                                    List.class,
                                    getModelAttribute(
                                            result,
                                            "expenseTrend"
                                    )
                            );

                    List<?> savings =
                            assertInstanceOf(
                                    List.class,
                                    getModelAttribute(
                                            result,
                                            "savingsTrend"
                                    )
                            );

                    assertEquals(
                            6,
                            incomes.size()
                    );

                    assertEquals(
                            6,
                            expenses.size()
                    );

                    assertEquals(
                            6,
                            savings.size()
                    );

                    for (int i = 0; i < 6; i++) {

                        BigDecimal income =
                                assertInstanceOf(
                                        BigDecimal.class,
                                        incomes.get(i)
                                );

                        BigDecimal expense =
                                assertInstanceOf(
                                        BigDecimal.class,
                                        expenses.get(i)
                                );

                        BigDecimal saving =
                                assertInstanceOf(
                                        BigDecimal.class,
                                        savings.get(i)
                                );

                        assertEquals(
                                0,
                                income.subtract(expense)
                                        .compareTo(saving)
                        );
                    }
                });
    }

    // ==========================================
    // TC-12: EXPENSE BREAKDOWN CHART
    // ==========================================

    @Test
    @DisplayName("TC-12: Generate category-wise expense chart data")
    void shouldGenerateExpenseChartData()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(result -> {

                    Collection<?> labels =
                            assertInstanceOf(
                                    Collection.class,
                                    getModelAttribute(
                                            result,
                                            "expenseLabels"
                                    )
                            );

                    Collection<?> values =
                            assertInstanceOf(
                                    Collection.class,
                                    getModelAttribute(
                                            result,
                                            "expenseValues"
                                    )
                            );

                    // keySet() and values() are
                    // collections, not necessarily Lists.

                    assertEquals(
                            List.of(
                                    "Food",
                                    "Travel",
                                    "Bills",
                                    "Shopping"
                            ),
                            new ArrayList<>(labels)
                    );

                    assertEquals(
                            moneyList(
                                    "12000",
                                    "8000",
                                    "6000",
                                    "4000"
                            ),
                            new ArrayList<>(values)
                    );

                    assertEquals(
                            labels.size(),
                            values.size()
                    );

                    BigDecimal total =
                            values.stream()
                                    .map(value ->
                                            assertInstanceOf(
                                                    BigDecimal.class,
                                                    value
                                            )
                                    )
                                    .reduce(
                                            BigDecimal.ZERO,
                                            BigDecimal::add
                                    );

                    assertMoney(
                            "30000.00",
                            total
                    );
                });
    }

    // ==========================================
    // TC-13: INCOME BREAKDOWN CHART
    // ==========================================

    @Test
    @DisplayName("TC-13: Generate income source chart data")
    void shouldGenerateIncomeChartData()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(result -> {

                    Collection<?> labels =
                            assertInstanceOf(
                                    Collection.class,
                                    getModelAttribute(
                                            result,
                                            "incomeLabels"
                                    )
                            );

                    Collection<?> values =
                            assertInstanceOf(
                                    Collection.class,
                                    getModelAttribute(
                                            result,
                                            "incomeValues"
                                    )
                            );

                    assertEquals(
                            List.of(
                                    "Salary",
                                    "Freelancing"
                            ),
                            new ArrayList<>(labels)
                    );

                    assertEquals(
                            moneyList(
                                    "40000",
                                    "10000"
                            ),
                            new ArrayList<>(values)
                    );

                    assertEquals(
                            labels.size(),
                            values.size()
                    );

                    BigDecimal total =
                            values.stream()
                                    .map(value ->
                                            assertInstanceOf(
                                                    BigDecimal.class,
                                                    value
                                            )
                                    )
                                    .reduce(
                                            BigDecimal.ZERO,
                                            BigDecimal::add
                                    );

                    assertMoney(
                            "50000.00",
                            total
                    );
                });
    }

    // ==========================================
    // TC-14: EMPTY ANALYTICS DASHBOARD
    // ==========================================

    @Test
    @DisplayName("TC-14: Display analytics safely when no financial data exists")
    void shouldDisplayEmptyAnalytics()
            throws Exception {

        AnalyticsDto emptyAnalytics =
                createEmptyAnalytics(TEST_PERIOD);

        mockDashboardData(
                emptyAnalytics,
                List.of()
        );

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(view().name("analytics"))
                .andExpect(model().attribute(
                        "analytics",
                        emptyAnalytics
                ))
                .andExpect(model().attribute(
                        "categoryBudgets",
                        List.of()
                ))
                .andExpect(result -> {

                    AnalyticsDto analytics =
                            assertInstanceOf(
                                    AnalyticsDto.class,
                                    getModelAttribute(
                                            result,
                                            "analytics"
                                    )
                            );

                    assertAll(

                            () -> assertMoney(
                                    "0",
                                    analytics.totalIncome()
                            ),

                            () -> assertMoney(
                                    "0",
                                    analytics.totalExpenses()
                            ),

                            () -> assertMoney(
                                    "0",
                                    analytics.netSavings()
                            ),

                            () -> assertMoney(
                                    "0",
                                    analytics.savingsRate()
                            ),

                            () -> assertMoney(
                                    "0",
                                    analytics.averageDailySpending()
                            ),

                            () -> assertEquals(
                                    0L,
                                    analytics.expenseCount()
                            ),

                            () -> assertEquals(
                                    0L,
                                    analytics.incomeCount()
                            ),

                            () -> assertEquals(
                                    "No Data",
                                    analytics.highestSpendingCategory()
                            ),

                            () -> assertMoney(
                                    "0",
                                    analytics.highestCategoryAmount()
                            ),

                            () -> assertEquals(
                                    "NO_DATA",
                                    analytics.financialStatus()
                            ),

                            () -> assertNull(
                                    getModelAttribute(
                                            result,
                                            "overallBudget"
                                    )
                            )
                    );

                    for (String attribute : List.of(
                            "expenseLabels",
                            "expenseValues",
                            "incomeLabels",
                            "incomeValues"
                    )) {

                        Collection<?> collection =
                                assertInstanceOf(
                                        Collection.class,
                                        getModelAttribute(
                                                result,
                                                attribute
                                        )
                                );

                        assertTrue(
                                collection.isEmpty()
                        );
                    }

                    List<?> trendLabels =
                            assertInstanceOf(
                                    List.class,
                                    getModelAttribute(
                                            result,
                                            "trendLabels"
                                    )
                            );

                    assertEquals(
                            6,
                            trendLabels.size()
                    );

                    // The real service generates six
                    // zero-valued months for empty data.

                    for (String attribute : List.of(
                            "incomeTrend",
                            "expenseTrend",
                            "savingsTrend"
                    )) {

                        List<?> trendValues =
                                assertInstanceOf(
                                        List.class,
                                        getModelAttribute(
                                                result,
                                                attribute
                                        )
                                );

                        assertEquals(
                                6,
                                trendValues.size()
                        );

                        for (Object value : trendValues) {

                            assertMoney(
                                    "0",
                                    assertInstanceOf(
                                            BigDecimal.class,
                                            value
                                    )
                            );
                        }
                    }
                });
    }

    // ==========================================
    // TC-15: USER-SPECIFIC DATA ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-15: Use authenticated identity for all analytics queries")
    void shouldProtectUserAnalytics()
            throws Exception {

        AnalyticsDto expected =
                createSampleAnalytics();

        List<BudgetSummaryDto> budgets =
                createSampleBudgets();

        mockDashboardData(
                expected,
                budgets
        );

        // Attempt to supply another user's identity
        // through unexpected query parameters.

        mockMvc.perform(
                        dashboardRequest()
                                .param(
                                        "userId",
                                        anotherUser.getId()
                                                .toString()
                                )
                                .param(
                                        "email",
                                        anotherUser.getEmail()
                                )
                                .param(
                                        "user.id",
                                        anotherUser.getId()
                                                .toString()
                                )
                                .param(
                                        "user.email",
                                        anotherUser.getEmail()
                                )
                                .param(
                                        "role",
                                        "ROLE_ADMIN"
                                )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("analytics"))
                .andExpect(model().attribute(
                        "userName",
                        TEST_NAME
                ))
                .andExpect(model().attribute(
                        "analytics",
                        expected
                ))
                .andExpect(model().attribute(
                        "overallBudget",
                        budgets.getFirst()
                ));

        InOrder order = inOrder(
                userService,
                analyticsService,
                budgetService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        order.verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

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
                userService,
                analyticsService,
                budgetService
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
    // HELPER: DEFAULT DASHBOARD MOCK DATA
    // ==========================================

    private void mockDashboardData() {

        mockDashboardData(
                createSampleAnalytics(),
                createSampleBudgets()
        );
    }

    // ==========================================
    // HELPER: PARAMETERIZED DASHBOARD MOCK DATA
    // AVOID DUPLICATE STUBBING
    // ==========================================

    private void mockDashboardData(
            AnalyticsDto analytics,
            List<BudgetSummaryDto> budgets
    ) {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(analytics);

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(budgets);
    }

    // ==========================================
    // HELPER: CREATE TEST USER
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
        result.setPassword("test-encoded-password");
        result.setRole("ROLE_USER");

        return result;
    }

    // ==========================================
    // HELPER: CREATE SAMPLE ANALYTICS
    // ==========================================

    private AnalyticsDto createSampleAnalytics() {

        Map<String, BigDecimal> categoryExpenses =
                new LinkedHashMap<>();

        categoryExpenses.put(
                "Food",
                money("12000")
        );

        categoryExpenses.put(
                "Travel",
                money("8000")
        );

        categoryExpenses.put(
                "Bills",
                money("6000")
        );

        categoryExpenses.put(
                "Shopping",
                money("4000")
        );

        Map<String, BigDecimal> incomeSources =
                new LinkedHashMap<>();

        incomeSources.put(
                "Salary",
                money("40000")
        );

        incomeSources.put(
                "Freelancing",
                money("10000")
        );

        List<MonthlyTrendDto> monthlyTrends =
                List.of(

                        createTrend(
                                "Aug 2097",
                                "35000",
                                "25000"
                        ),

                        createTrend(
                                "Sep 2097",
                                "40000",
                                "28000"
                        ),

                        createTrend(
                                "Oct 2097",
                                "42000",
                                "30000"
                        ),

                        createTrend(
                                "Nov 2097",
                                "45000",
                                "29000"
                        ),

                        createTrend(
                                "Dec 2097",
                                "48000",
                                "32000"
                        ),

                        createTrend(
                                "Jan 2098",
                                "50000",
                                "30000"
                        )
                );

        return new AnalyticsDto(

                money("50000"),

                money("30000"),

                money("20000"),

                money("40"),

                money("967.74"),

                12L,

                2L,

                "Food",

                money("12000"),

                "HEALTHY",

                categoryExpenses,

                incomeSources,

                monthlyTrends
        );
    }

    // ==========================================
    // HELPER: CREATE EMPTY ANALYTICS
    // ==========================================

    private AnalyticsDto createEmptyAnalytics(
            YearMonth period
    ) {

        List<MonthlyTrendDto> monthlyTrends =
                new ArrayList<>();

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "MMM yyyy",
                        Locale.ENGLISH
                );

        for (int i = 5; i >= 0; i--) {

            YearMonth trendPeriod =
                    period.minusMonths(i);

            monthlyTrends.add(
                    new MonthlyTrendDto(
                            trendPeriod.format(formatter),
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO
                    )
            );
        }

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

                List.copyOf(monthlyTrends)
        );
    }

    // ==========================================
    // HELPER: CREATE MONTHLY TREND
    // ==========================================

    private MonthlyTrendDto createTrend(
            String month,
            String incomeAmount,
            String expenseAmount
    ) {

        BigDecimal income =
                money(incomeAmount);

        BigDecimal expenses =
                money(expenseAmount);

        BigDecimal savings =
                income.subtract(expenses);

        return new MonthlyTrendDto(
                month,
                income,
                expenses,
                savings
        );
    }

    // ==========================================
    // HELPER: CREATE SAMPLE BUDGETS
    // ==========================================

    private List<BudgetSummaryDto> createSampleBudgets() {

        return List.of(

                createBudgetSummary(
                        1L,
                        "Overall",
                        "35000",
                        "30000",
                        "WARNING"
                ),

                createBudgetSummary(
                        2L,
                        "Food",
                        "15000",
                        "12000",
                        "WARNING"
                ),

                createBudgetSummary(
                        3L,
                        "Travel",
                        "7000",
                        "8000",
                        "EXCEEDED"
                ),

                createBudgetSummary(
                        4L,
                        "Bills",
                        "10000",
                        "6000",
                        "SAFE"
                )
        );
    }

    // ==========================================
    // HELPER: CREATE BUDGET SUMMARY
    // ==========================================

    private BudgetSummaryDto createBudgetSummary(
            Long id,
            String category,
            String budgetAmount,
            String spentAmount,
            String status
    ) {

        BigDecimal budget =
                money(budgetAmount);

        BigDecimal spent =
                money(spentAmount);

        BigDecimal remaining =
                budget.subtract(spent);

        BigDecimal utilization = spent
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        budget,
                        2,
                        RoundingMode.HALF_UP
                );

        BigDecimal progress = utilization
                .min(BigDecimal.valueOf(100))
                .max(BigDecimal.ZERO);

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
    // HELPER: ANALYTICS DASHBOARD REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder dashboardRequest() {

        return get("/analytics")
                .principal(principal)
                .param(
                        "month",
                        String.valueOf(TEST_MONTH)
                )
                .param(
                        "year",
                        String.valueOf(TEST_YEAR)
                );
    }

    // ==========================================
    // HELPER: GET MODEL ATTRIBUTE
    // ==========================================

    private Object getModelAttribute(
            MvcResult result,
            String attribute
    ) {

        assertNotNull(
                result.getModelAndView(),
                "ModelAndView must not be null"
        );

        Map<String, Object> model =
                result.getModelAndView()
                        .getModel();

        assertTrue(
                model.containsKey(attribute),
                "Missing model attribute: " + attribute
        );

        return model.get(attribute);
    }

    // ==========================================
    // HELPER: CREATE BIGDECIMAL AMOUNT
    // ==========================================

    private BigDecimal money(String amount) {

        return new BigDecimal(amount)
                .setScale(
                        2,
                        RoundingMode.HALF_UP
                );
    }

    // ==========================================
    // HELPER: CREATE FINANCIAL VALUE LIST
    // ==========================================

    private List<BigDecimal> moneyList(
            String... amounts
    ) {

        List<BigDecimal> values =
                new ArrayList<>();

        for (String amount : amounts) {

            values.add(
                    money(amount)
            );
        }

        return List.copyOf(values);
    }

    // ==========================================
    // HELPER: ASSERT FINANCIAL AMOUNT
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
