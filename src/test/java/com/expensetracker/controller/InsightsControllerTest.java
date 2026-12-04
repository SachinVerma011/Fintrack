
package com.expensetracker.controller;

import com.expensetracker.dto.FinancialHealthScoreDto;
import com.expensetracker.dto.FinancialInsightDto;
import com.expensetracker.dto.FinancialInsightsDto;
import com.expensetracker.dto.MonthlyComparisonDto;
import com.expensetracker.entity.User;
import com.expensetracker.service.FinancialInsightsService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Insights Controller Tests")
class InsightsControllerTest {

    @Mock
    private FinancialInsightsService financialInsightsService;

    @Mock
    private UserService userService;

    @InjectMocks
    private InsightsController insightsController;

    private MockMvc mockMvc;

    private User user;

    private User anotherUser;

    private Principal principal;

    private static final int TEST_MONTH = 1;

    private static final int TEST_YEAR = 2098;

    private static final String TEST_EMAIL =
            "insights-test@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Insights User";

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern(
                    "MMMM yyyy",
                    Locale.ENGLISH
            );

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
                "Another Insights User",
                "another@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        InternalResourceViewResolver resolver =
                new InternalResourceViewResolver();

        resolver.setPrefix("/templates/");

        resolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(insightsController)
                .setViewResolvers(resolver)
                .build();
    }

    // ==========================================
    // TC-01: INSIGHTS DASHBOARD
    // ==========================================

    @Test
    @DisplayName("TC-01: Display insights dashboard")
    void shouldDisplayInsightsDashboard() throws Exception {

        FinancialInsightsDto data =
                createDefaultInsights();

        mockDashboard(data);

        mockMvc.perform(insightsRequest())

                .andExpect(status().isOk())

                .andExpect(model().attributeExists(
                        "userName",
                        "financialInsights",
                        "healthScore",
                        "comparison",
                        "insights",
                        "selectedMonth",
                        "selectedYear",
                        "monthLabel",
                        "months"
                ))

                .andExpect(model().attribute(
                        "financialInsights",
                        data
                ))

                .andExpect(model().attribute(
                        "selectedMonth",
                        TEST_MONTH
                ))

                .andExpect(model().attribute(
                        "selectedYear",
                        TEST_YEAR
                ))

                .andExpect(model().attribute(
                        "monthLabel",
                        "January 2098"
                ));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(
                userService,
                financialInsightsService
        );
    }

    // ==========================================
    // TC-02: CORRECT THYMELEAF VIEW
    // ==========================================

    @Test
    @DisplayName("TC-02: Return correct insights view")
    void shouldReturnInsightsView() throws Exception {

        mockDashboard(createDefaultInsights());

        mockMvc.perform(insightsRequest())

                .andExpect(status().isOk())

                .andExpect(view().name("insights"))

                .andExpect(forwardedUrl(
                        "/templates/insights.html"
                ));
    }

    // ==========================================
    // TC-03: AUTHENTICATED USER DETAILS
    // ==========================================

    @Test
    @DisplayName("TC-03: Display authenticated user and months")
    void shouldDisplayUserAndMonths() throws Exception {

        mockDashboard(createDefaultInsights());

        MvcResult result = mockMvc.perform(
                        insightsRequest()
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "userName",
                        TEST_NAME
                ))

                .andReturn();

        Month[] months = assertInstanceOf(
                Month[].class,
                getModelAttribute(result, "months")
        );

        assertArrayEquals(
                Month.values(),
                months
        );

        assertEquals(12, months.length);

        assertEquals(
                Month.JANUARY,
                months[0]
        );

        assertEquals(
                Month.DECEMBER,
                months[11]
        );

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());
    }

    // ==========================================
    // TC-04: DEFAULT REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-04: Use current month and year")
    void shouldUseDefaultReportingPeriod() throws Exception {

        mockCurrentUser();

        mockDynamicInsights();

        YearMonth before = YearMonth.now();

        MvcResult result = mockMvc.perform(
                        get("/insights")
                                .principal(principal)
                )

                .andExpect(status().isOk())

                .andReturn();

        YearMonth after = YearMonth.now();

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
                selectedPeriod.equals(before)
                        || selectedPeriod.equals(after)
        );

        assertEquals(
                selectedPeriod.format(MONTH_FORMAT),
                getModelAttribute(
                        result,
                        "monthLabel"
                )
        );

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        selectedMonth,
                        selectedYear
                );
    }

    // ==========================================
    // TC-05: CUSTOM REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-05: Apply custom and partial reporting periods")
    void shouldApplyCustomReportingPeriod() throws Exception {

        mockCurrentUser();

        mockDynamicInsights();

        // Custom month and year.

        mockMvc.perform(
                        customInsightsRequest(
                                6,
                                2097
                        )
                )

                .andExpect(status().isOk())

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
                ));

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        6,
                        2097
                );

        // Only month supplied.

        YearMonth beforeMonthOnly =
                YearMonth.now();

        MvcResult monthOnly = mockMvc.perform(
                        get("/insights")
                                .principal(principal)
                                .param("month", "3")
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "selectedMonth",
                        3
                ))

                .andReturn();

        YearMonth afterMonthOnly =
                YearMonth.now();

        Integer selectedYear = assertInstanceOf(
                Integer.class,
                getModelAttribute(
                        monthOnly,
                        "selectedYear"
                )
        );

        assertTrue(
                selectedYear
                        == beforeMonthOnly.getYear()

                        || selectedYear
                        == afterMonthOnly.getYear()
        );

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        3,
                        selectedYear
                );

        // Only year supplied.

        YearMonth beforeYearOnly =
                YearMonth.now();

        MvcResult yearOnly = mockMvc.perform(
                        get("/insights")
                                .principal(principal)
                                .param("year", "2096")
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "selectedYear",
                        2096
                ))

                .andReturn();

        YearMonth afterYearOnly =
                YearMonth.now();

        Integer selectedMonth = assertInstanceOf(
                Integer.class,
                getModelAttribute(
                        yearOnly,
                        "selectedMonth"
                )
        );

        assertTrue(
                selectedMonth
                        == beforeYearOnly.getMonthValue()

                        || selectedMonth
                        == afterYearOnly.getMonthValue()
        );

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        selectedMonth,
                        2096
                );

        // Minimum valid reporting period.

        mockMvc.perform(
                        customInsightsRequest(
                                1,
                                2000
                        )
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "monthLabel",
                        "January 2000"
                ));

        // Maximum valid reporting period.

        mockMvc.perform(
                        customInsightsRequest(
                                12,
                                2100
                        )
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "monthLabel",
                        "December 2100"
                ));

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        1,
                        2000
                );

        verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        12,
                        2100
                );

        verify(userService, times(5))
                .findByEmail(TEST_EMAIL);

        verifyNoMoreInteractions(
                financialInsightsService
        );
    }

    // ==========================================
    // TC-06: INVALID MONTH VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-06: Reject invalid reporting months")
    void shouldRejectInvalidMonths() throws Exception {

        mockCurrentUser();

        for (String month :
                List.of("0", "13", "-1")) {

            MvcResult result = mockMvc.perform(
                            get("/insights")
                                    .principal(principal)
                                    .param("month", month)
                                    .param("year", "2098")
                    )

                    .andExpect(status().isBadRequest())

                    .andReturn();

            ResponseStatusException exception =
                    assertInstanceOf(
                            ResponseStatusException.class,
                            result.getResolvedException()
                    );

            assertEquals(
                    "Month must be between 1 and 12",
                    exception.getReason()
            );
        }

        // Invalid numeric parameter.

        mockMvc.perform(
                        get("/insights")
                                .principal(principal)
                                .param("month", "invalid")
                                .param("year", "2098")
                )

                .andExpect(status().isBadRequest());

        // User resolution happens before period
        // validation for valid integer parameters.

        verify(userService, times(3))
                .findByEmail(TEST_EMAIL);

        verifyNoInteractions(
                financialInsightsService
        );
    }

    // ==========================================
    // TC-07: INVALID YEAR VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-07: Reject invalid reporting years")
    void shouldRejectInvalidYears() throws Exception {

        mockCurrentUser();

        for (String year :
                List.of("1999", "2101", "-1")) {

            MvcResult result = mockMvc.perform(
                            get("/insights")
                                    .principal(principal)
                                    .param("month", "1")
                                    .param("year", year)
                    )

                    .andExpect(status().isBadRequest())

                    .andReturn();

            ResponseStatusException exception =
                    assertInstanceOf(
                            ResponseStatusException.class,
                            result.getResolvedException()
                    );

            assertEquals(
                    "Year must be between 2000 and 2100",
                    exception.getReason()
            );
        }

        // Invalid numeric parameter.

        mockMvc.perform(
                        get("/insights")
                                .principal(principal)
                                .param("month", "1")
                                .param("year", "invalid")
                )

                .andExpect(status().isBadRequest());

        verify(userService, times(3))
                .findByEmail(TEST_EMAIL);

        verifyNoInteractions(
                financialInsightsService
        );
    }

    // ==========================================
    // TC-08: FINANCIAL HEALTH SCORE
    // ==========================================

    @Test
    @DisplayName("TC-08: Display financial health score")
    void shouldDisplayFinancialHealthScore() throws Exception {

        FinancialInsightsDto data =
                createDefaultInsights();

        mockDashboard(data);

        MvcResult result = mockMvc.perform(
                        insightsRequest()
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "healthScore",
                        data.healthScore()
                ))

                .andReturn();

        FinancialHealthScoreDto healthScore =
                assertInstanceOf(
                        FinancialHealthScoreDto.class,
                        getModelAttribute(
                                result,
                                "healthScore"
                        )
                );

        assertSame(
                data.healthScore(),
                healthScore
        );

        assertEquals(
                Integer.valueOf(85),
                healthScore.score()
        );

        assertEquals(
                "EXCELLENT",
                healthScore.status()
        );

        assertEquals(
                40,
                healthScore.savingsScore()
        );

        assertEquals(
                25,
                healthScore.expenseScore()
        );

        assertEquals(
                12,
                healthScore.budgetScore()
        );

        assertEquals(
                8,
                healthScore.trendScore()
        );

        assertEquals(
                healthScore.score().intValue(),

                healthScore.savingsScore()
                        + healthScore.expenseScore()
                        + healthScore.budgetScore()
                        + healthScore.trendScore()
        );

        assertFalse(
                healthScore.description().isBlank()
        );
    }

    // ==========================================
    // TC-09: MONTHLY COMPARISON
    // ==========================================

    @Test
    @DisplayName("TC-09: Display month-over-month comparison")
    void shouldDisplayMonthlyComparison() throws Exception {

        FinancialInsightsDto data =
                createDefaultInsights();

        mockDashboard(data);

        MvcResult result = mockMvc.perform(
                        insightsRequest()
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "comparison",
                        data.monthlyComparison()
                ))

                .andReturn();

        MonthlyComparisonDto comparison =
                assertInstanceOf(
                        MonthlyComparisonDto.class,
                        getModelAttribute(
                                result,
                                "comparison"
                        )
                );

        assertSame(
                data.monthlyComparison(),
                comparison
        );

        assertEquals(
                "January 2098",
                comparison.currentMonth()
        );

        assertEquals(
                "December 2097",
                comparison.previousMonth()
        );

        assertMoney(
                "50000.00",
                comparison.currentIncome()
        );

        assertMoney(
                "40000.00",
                comparison.previousIncome()
        );

        assertMoney(
                "25.00",
                comparison.incomeChangePercentage()
        );

        assertMoney(
                "30000.00",
                comparison.currentExpenses()
        );

        assertMoney(
                "28000.00",
                comparison.previousExpenses()
        );

        assertMoney(
                "7.14",
                comparison.expenseChangePercentage()
        );

        assertMoney(
                "20000.00",
                comparison.currentSavings()
        );

        assertMoney(
                "12000.00",
                comparison.previousSavings()
        );

        assertMoney(
                "66.67",
                comparison.savingsChangePercentage()
        );
    }

    // ==========================================
    // TC-10: SMART RECOMMENDATIONS
    // ==========================================

    @Test
    @DisplayName("TC-10: Display smart financial recommendations")
    void shouldDisplayFinancialRecommendations()
            throws Exception {

        FinancialInsightsDto data =
                createDefaultInsights();

        mockDashboard(data);

        MvcResult result = mockMvc.perform(
                        insightsRequest()
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "insights",
                        data.insights()
                ))

                .andReturn();

        List<?> recommendations =
                assertInstanceOf(
                        List.class,
                        getModelAttribute(
                                result,
                                "insights"
                        )
                );

        assertEquals(
                4,
                recommendations.size()
        );

        assertEquals(
                data.insights(),
                recommendations
        );

        FinancialInsightDto first =
                assertInstanceOf(
                        FinancialInsightDto.class,
                        recommendations.get(0)
                );

        assertEquals(
                "BUDGET_EXCEEDED_1",
                first.code()
        );

        assertEquals(
                "BUDGET",
                first.category()
        );

        assertEquals(
                "CRITICAL",
                first.severity()
        );

        for (Object item : recommendations) {

            FinancialInsightDto insight =
                    assertInstanceOf(
                            FinancialInsightDto.class,
                            item
                    );

            assertFalse(insight.code().isBlank());

            assertFalse(insight.category().isBlank());

            assertFalse(insight.severity().isBlank());

            assertFalse(insight.title().isBlank());

            assertFalse(insight.message().isBlank());

            assertFalse(
                    insight.recommendation().isBlank()
            );
        }
    }

    // ==========================================
    // TC-11: INSIGHT SEVERITY AND COUNTS
    // ==========================================

    @Test
    @DisplayName("TC-11: Preserve insight severity and counts")
    void shouldDisplayInsightSeverityCounts()
            throws Exception {

        FinancialInsightsDto data =
                createDefaultInsights();

        mockDashboard(data);

        MvcResult result = mockMvc.perform(
                        insightsRequest()
                )

                .andExpect(status().isOk())

                .andReturn();

        FinancialInsightsDto actual =
                getFinancialInsights(result);

        assertEquals(
                4L,
                actual.totalInsights()
        );

        assertEquals(
                1L,
                actual.positiveInsights()
        );

        assertEquals(
                1L,
                actual.informationalInsights()
        );

        assertEquals(
                1L,
                actual.warningInsights()
        );

        assertEquals(
                1L,
                actual.criticalInsights()
        );

        assertEquals(
                actual.totalInsights(),

                actual.positiveInsights()
                        + actual.informationalInsights()
                        + actual.warningInsights()
                        + actual.criticalInsights()
        );

        assertEquals(
                actual.totalInsights(),
                actual.insights().size()
        );

        List<String> severities =
                actual.insights()
                        .stream()
                        .map(FinancialInsightDto::severity)
                        .toList();

        assertEquals(
                List.of(
                        "CRITICAL",
                        "WARNING",
                        "SUCCESS",
                        "INFO"
                ),
                severities
        );

        assertEquals(
                data.insights(),
                actual.insights()
        );
    }

    // ==========================================
    // TC-12: FINANCIAL SUMMARY
    // ==========================================

    @Test
    @DisplayName("TC-12: Display financial summary")
    void shouldDisplayFinancialSummary() throws Exception {

        FinancialInsightsDto data =
                createDefaultInsights();

        mockDashboard(data);

        MvcResult result = mockMvc.perform(
                        insightsRequest()
                )

                .andExpect(status().isOk())

                .andReturn();

        FinancialInsightsDto actual =
                getFinancialInsights(result);

        assertSame(data, actual);

        assertEquals(
                TEST_NAME,
                actual.userName()
        );

        assertEquals(
                Integer.valueOf(TEST_MONTH),
                actual.month()
        );

        assertEquals(
                Integer.valueOf(TEST_YEAR),
                actual.year()
        );

        assertEquals(
                "January 2098",
                actual.monthLabel()
        );

        assertMoney(
                "50000.00",
                actual.totalIncome()
        );

        assertMoney(
                "30000.00",
                actual.totalExpenses()
        );

        assertMoney(
                "20000.00",
                actual.netSavings()
        );

        assertMoney(
                "40.00",
                actual.savingsRate()
        );

        assertEquals(
                "Food",
                actual.highestSpendingCategory()
        );

        assertMoney(
                "12000.00",
                actual.highestCategoryAmount()
        );

        assertEquals(
                actual.netSavings(),

                actual.totalIncome()
                        .subtract(actual.totalExpenses())
        );
    }

    // ==========================================
    // TC-13: EMPTY FINANCIAL DATA
    // ==========================================

    @Test
    @DisplayName("TC-13: Handle empty financial data")
    void shouldHandleEmptyFinancialData()
            throws Exception {

        FinancialInsightsDto emptyData =
                createEmptyInsights();

        mockDashboard(emptyData);

        MvcResult result = mockMvc.perform(
                        insightsRequest()
                )

                .andExpect(status().isOk())

                .andExpect(view().name("insights"))

                .andExpect(model().attribute(
                        "financialInsights",
                        emptyData
                ))

                .andExpect(model().attribute(
                        "healthScore",
                        emptyData.healthScore()
                ))

                .andExpect(model().attribute(
                        "comparison",
                        emptyData.monthlyComparison()
                ))

                .andExpect(model().attribute(
                        "insights",
                        emptyData.insights()
                ))

                .andReturn();

        FinancialInsightsDto actual =
                getFinancialInsights(result);

        assertMoney(
                "0",
                actual.totalIncome()
        );

        assertMoney(
                "0",
                actual.totalExpenses()
        );

        assertMoney(
                "0",
                actual.netSavings()
        );

        assertMoney(
                "0",
                actual.savingsRate()
        );

        assertEquals(
                "No Data",
                actual.highestSpendingCategory()
        );

        assertNull(
                actual.healthScore().score()
        );

        assertEquals(
                "INSUFFICIENT_DATA",
                actual.healthScore().status()
        );

        assertEquals(
                0,
                actual.healthScore().savingsScore()
        );

        assertEquals(
                0,
                actual.healthScore().expenseScore()
        );

        assertEquals(
                0,
                actual.healthScore().budgetScore()
        );

        assertEquals(
                0,
                actual.healthScore().trendScore()
        );

        assertNull(
                actual.monthlyComparison()
                        .incomeChangePercentage()
        );

        assertNull(
                actual.monthlyComparison()
                        .expenseChangePercentage()
        );

        assertNull(
                actual.monthlyComparison()
                        .savingsChangePercentage()
        );

        assertEquals(
                1L,
                actual.totalInsights()
        );

        assertEquals(
                1L,
                actual.informationalInsights()
        );

        assertEquals(
                0L,
                actual.positiveInsights()
        );

        assertEquals(
                0L,
                actual.warningInsights()
        );

        assertEquals(
                0L,
                actual.criticalInsights()
        );

        assertEquals(
                "NO_FINANCIAL_DATA",
                actual.insights().get(0).code()
        );

        assertEquals(
                "INFO",
                actual.insights().get(0).severity()
        );
    }

    // ==========================================
    // TC-14: UNAUTHENTICATED ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-14: Reject missing authenticated principal")
    void shouldRejectUnauthenticatedAccess()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/insights")
                                .param("month", "1")
                                .param("year", "2098")
                )

                .andExpect(status().isUnauthorized())

                .andReturn();

        ResponseStatusException exception =
                assertInstanceOf(
                        ResponseStatusException.class,
                        result.getResolvedException()
                );

        assertEquals(
                "Authentication is required",
                exception.getReason()
        );

        // Authentication precedes period validation.

        mockMvc.perform(
                        get("/insights")
                                .param("month", "13")
                                .param("year", "2098")
                )

                .andExpect(status().isUnauthorized());

        verifyNoInteractions(
                userService,
                financialInsightsService
        );
    }

    // ==========================================
    // TC-15: USER DATA ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-15: Protect user-specific financial insights")
    void shouldProtectUserSpecificInsights()
            throws Exception {

        FinancialInsightsDto data =
                createDefaultInsights();

        mockDashboard(data);

        // Attempt to override authenticated identity.

        MvcResult result = mockMvc.perform(
                        insightsRequest()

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

                                .param(
                                        "role",
                                        "ROLE_ADMIN"
                                )

                                .param(
                                        "user.role",
                                        "ROLE_ADMIN"
                                )
                )

                .andExpect(status().isOk())

                .andExpect(model().attribute(
                        "userName",
                        TEST_NAME
                ))

                .andExpect(model().attribute(
                        "financialInsights",
                        data
                ))

                .andReturn();

        FinancialInsightsDto actual =
                getFinancialInsights(result);

        assertEquals(
                TEST_NAME,
                actual.userName()
        );

        assertNotEquals(
                anotherUser.getName(),
                actual.userName()
        );

        InOrder order = inOrder(
                userService,
                financialInsightsService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(financialInsightsService)
                .getFinancialInsights(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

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
    // HELPER: MOCK AUTHENTICATED USER
    // ==========================================

    private void mockCurrentUser() {

        when(userService.findByEmail(TEST_EMAIL))
                .thenReturn(user);
    }

    // ==========================================
    // HELPER: MOCK DASHBOARD
    // ==========================================

    private void mockDashboard(
            FinancialInsightsDto data
    ) {

        mockCurrentUser();

        when(financialInsightsService
                .getFinancialInsights(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                ))

                .thenReturn(data);
    }

    // ==========================================
    // HELPER: DYNAMIC PERIOD MOCK
    // ==========================================

    private void mockDynamicInsights() {

        when(financialInsightsService
                .getFinancialInsights(
                        eq(user),
                        anyInt(),
                        anyInt()
                ))

                .thenAnswer(invocation -> {

                    int month =
                            invocation.getArgument(1);

                    int year =
                            invocation.getArgument(2);

                    return createInsights(
                            month,
                            year
                    );
                });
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
    // HELPER: DEFAULT INSIGHTS
    // ==========================================

    private FinancialInsightsDto createDefaultInsights() {

        return createInsights(
                TEST_MONTH,
                TEST_YEAR
        );
    }

    // ==========================================
    // HELPER: CREATE FINANCIAL INSIGHTS
    // ==========================================

    private FinancialInsightsDto createInsights(
            int month,
            int year
    ) {

        YearMonth currentPeriod =
                YearMonth.of(year, month);

        YearMonth previousPeriod =
                currentPeriod.minusMonths(1);

        FinancialHealthScoreDto healthScore =
                new FinancialHealthScoreDto(

                        85,

                        "EXCELLENT",

                        40,

                        25,

                        12,

                        8,

                        "Your financial indicators are performing well."
                );

        MonthlyComparisonDto comparison =
                new MonthlyComparisonDto(

                        currentPeriod.format(MONTH_FORMAT),

                        previousPeriod.format(MONTH_FORMAT),

                        new BigDecimal("50000.00"),

                        new BigDecimal("40000.00"),

                        new BigDecimal("25.00"),

                        new BigDecimal("30000.00"),

                        new BigDecimal("28000.00"),

                        new BigDecimal("7.14"),

                        new BigDecimal("20000.00"),

                        new BigDecimal("12000.00"),

                        new BigDecimal("66.67")
                );

        List<FinancialInsightDto> insights =
                List.of(

                        new FinancialInsightDto(

                                "BUDGET_EXCEEDED_1",

                                "BUDGET",

                                "CRITICAL",

                                "Food Budget Exceeded",

                                "Your food budget has been exceeded.",

                                "Review further discretionary spending."
                        ),

                        new FinancialInsightDto(

                                "BUDGET_WARNING_2",

                                "BUDGET",

                                "WARNING",

                                "Travel Budget Alert",

                                "Your travel budget is approaching its limit.",

                                "Monitor remaining travel expenses."
                        ),

                        new FinancialInsightDto(

                                "EXCELLENT_SAVINGS",

                                "SAVINGS",

                                "SUCCESS",

                                "Excellent Savings Performance",

                                "Your recorded savings rate is 40.00%.",

                                "Maintain consistent savings habits."
                        ),

                        new FinancialInsightDto(

                                "TOP_SPENDING_CATEGORY",

                                "SPENDING",

                                "INFO",

                                "Highest Spending Category",

                                "Food is your largest spending category.",

                                "Monitor category-wise spending."
                        )
                );

        return new FinancialInsightsDto(

                TEST_NAME,

                month,

                year,

                currentPeriod.format(MONTH_FORMAT),

                new BigDecimal("50000.00"),

                new BigDecimal("30000.00"),

                new BigDecimal("20000.00"),

                new BigDecimal("40.00"),

                "Food",

                new BigDecimal("12000.00"),

                healthScore,

                comparison,

                insights,

                4L,

                1L,

                1L,

                1L,

                1L
        );
    }

    // ==========================================
    // HELPER: EMPTY FINANCIAL INSIGHTS
    // ==========================================

    private FinancialInsightsDto createEmptyInsights() {

        FinancialHealthScoreDto healthScore =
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

        MonthlyComparisonDto comparison =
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

        List<FinancialInsightDto> insights =
                List.of(

                        new FinancialInsightDto(

                                "NO_FINANCIAL_DATA",

                                "GENERAL",

                                "INFO",

                                "Start Your Financial Journey",

                                "No income or expense transactions "
                                        + "are available for this reporting period.",

                                "Record your income and expenses "
                                        + "to unlock personalized financial insights."
                        )
                );

        return new FinancialInsightsDto(

                TEST_NAME,

                TEST_MONTH,

                TEST_YEAR,

                "January 2098",

                BigDecimal.ZERO,

                BigDecimal.ZERO,

                BigDecimal.ZERO,

                BigDecimal.ZERO,

                "No Data",

                BigDecimal.ZERO,

                healthScore,

                comparison,

                insights,

                1L,

                0L,

                1L,

                0L,

                0L
        );
    }

    // ==========================================
    // HELPER: DEFAULT REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder insightsRequest() {

        return customInsightsRequest(
                TEST_MONTH,
                TEST_YEAR
        );
    }

    // ==========================================
    // HELPER: CUSTOM REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder customInsightsRequest(
            int month,
            int year
    ) {

        return get("/insights")

                .principal(principal)

                .param(
                        "month",
                        String.valueOf(month)
                )

                .param(
                        "year",
                        String.valueOf(year)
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
                result.getModelAndView()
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
    // HELPER: GET FINANCIAL INSIGHTS
    // ==========================================

    private FinancialInsightsDto getFinancialInsights(
            MvcResult result
    ) {

        return assertInstanceOf(

                FinancialInsightsDto.class,

                getModelAttribute(
                        result,
                        "financialInsights"
                )
        );
    }

    // ==========================================
    // HELPER: ASSERT MONEY
    // ==========================================

    private void assertMoney(
            String expected,
            BigDecimal actual
    ) {

        assertNotNull(actual);

        assertEquals(

                0,

                new BigDecimal(expected)
                        .compareTo(actual),

                "Expected: " + expected
                        + ", Actual: " + actual
        );
    }
}
