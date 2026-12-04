
package com.expensetracker.controller.api;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.MonthlyTrendDto;
import com.expensetracker.entity.User;
import com.expensetracker.exception.GlobalApiExceptionHandler;
import com.expensetracker.service.AnalyticsService;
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
import java.security.Principal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Analytics REST API Tests")
class AnalyticsRestControllerTest {

    @Mock
    private AnalyticsService analyticsService;

    @Mock
    private UserService userService;

    @InjectMocks
    private AnalyticsRestController analyticsRestController;

    private MockMvc mockMvc;

    private User user;

    private User anotherUser;

    private Principal principal;

    private AnalyticsDto analytics;

    private static final String BASE_URL =
            "/api/v1/analytics";

    private static final String TEST_EMAIL =
            "analytics-api@fintrack.example";

    private static final int TEST_MONTH = 1;

    private static final int TEST_YEAR = 2098;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        user = createUser(
                1L,
                "FinTrack Analytics API User",
                TEST_EMAIL
        );

        anotherUser = createUser(
                2L,
                "Another Analytics User",
                "another-analytics@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        analytics = createAnalytics("HEALTHY");

        mockMvc = MockMvcBuilders
                .standaloneSetup(analyticsRestController)
                .setControllerAdvice(
                        new GlobalApiExceptionHandler()
                )
                .build();
    }

    // ==========================================
    // TC-01: COMPLETE FINANCIAL ANALYTICS
    // ==========================================

    @Test
    @DisplayName("TC-01: Get complete financial analytics")
    void shouldGetCompleteAnalytics()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$").isMap())

                .andExpect(jsonPath("$.totalIncome")
                        .value(50000.00))

                .andExpect(jsonPath("$.totalExpenses")
                        .value(30000.00))

                .andExpect(jsonPath("$.netSavings")
                        .value(20000.00))

                .andExpect(jsonPath("$.financialStatus")
                        .value("HEALTHY"));

        InOrder order = inOrder(
                userService,
                analyticsService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(
                userService,
                analyticsService
        );
    }

    // ==========================================
    // TC-02: JSON RESPONSE STRUCTURE
    // ==========================================

    @Test
    @DisplayName("TC-02: Verify complete analytics JSON structure")
    void shouldReturnCorrectJsonStructure()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.totalIncome")
                        .isNumber())

                .andExpect(jsonPath("$.totalExpenses")
                        .isNumber())

                .andExpect(jsonPath("$.netSavings")
                        .isNumber())

                .andExpect(jsonPath("$.savingsRate")
                        .isNumber())

                .andExpect(jsonPath("$.averageDailySpending")
                        .isNumber())

                .andExpect(jsonPath("$.expenseCount")
                        .isNumber())

                .andExpect(jsonPath("$.incomeCount")
                        .isNumber())

                .andExpect(jsonPath("$.highestSpendingCategory")
                        .isString())

                .andExpect(jsonPath("$.highestCategoryAmount")
                        .isNumber())

                .andExpect(jsonPath("$.financialStatus")
                        .isString())

                .andExpect(jsonPath("$.categoryExpenses")
                        .isMap())

                .andExpect(jsonPath("$.incomeSources")
                        .isMap())

                .andExpect(jsonPath("$.monthlyTrends")
                        .isArray())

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
    // TC-03: FINANCIAL TOTALS
    // ==========================================

    @Test
    @DisplayName("TC-03: Verify income, expenses and savings")
    void shouldReturnCorrectFinancialTotals()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.totalIncome")
                        .value(50000.00))

                .andExpect(jsonPath("$.totalExpenses")
                        .value(30000.00))

                .andExpect(jsonPath("$.netSavings")
                        .value(20000.00));

        verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-04: SAVINGS RATE AND AVERAGE SPENDING
    // ==========================================

    @Test
    @DisplayName("TC-04: Verify savings rate and average spending")
    void shouldReturnSavingsRateAndAverageSpending()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.savingsRate")
                        .value(40.00))

                .andExpect(jsonPath("$.averageDailySpending")
                        .value(967.74));
    }

    // ==========================================
    // TC-05: TRANSACTION COUNTS
    // ==========================================

    @Test
    @DisplayName("TC-05: Verify income and expense counts")
    void shouldReturnTransactionCounts()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.expenseCount")
                        .value(15))

                .andExpect(jsonPath("$.incomeCount")
                        .value(3));
    }

    // ==========================================
    // TC-06: HIGHEST SPENDING CATEGORY
    // ==========================================

    @Test
    @DisplayName("TC-06: Verify highest spending category")
    void shouldReturnHighestSpendingCategory()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.highestSpendingCategory")
                        .value("Food"))

                .andExpect(jsonPath("$.highestCategoryAmount")
                        .value(12000.00))

                .andExpect(jsonPath("$.categoryExpenses.Food")
                        .value(12000.00));
    }

    // ==========================================
    // TC-07: FINANCIAL STATUS RESPONSE
    // ==========================================

    @Test
    @DisplayName("TC-07: Return all supported financial statuses")
    void shouldReturnFinancialStatuses()
            throws Exception {

        mockCurrentUser();

        List<String> statuses = List.of(
                "HEALTHY",
                "MODERATE",
                "NEEDS_ATTENTION",
                "DEFICIT",
                "NO_INCOME",
                "NO_DATA"
        );

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(
                createAnalytics("HEALTHY"),
                createAnalytics("MODERATE"),
                createAnalytics("NEEDS_ATTENTION"),
                createAnalytics("DEFICIT"),
                createAnalytics("NO_INCOME"),
                createEmptyAnalytics()
        );

        for (String financialStatus : statuses) {

            mockMvc.perform(periodRequest(BASE_URL))

                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.financialStatus")
                            .value(financialStatus));
        }

        verify(analyticsService, times(6))
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-08: DEFAULT REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-08: Default to current month and year")
    void shouldUseDefaultReportingPeriod()
            throws Exception {

        mockAnyPeriod();

        YearMonth before = YearMonth.now();

        for (String path : endpoints()) {

            mockMvc.perform(
                            get(path)
                                    .principal(principal)
                    )
                    .andExpect(status().isOk());
        }

        YearMonth after = YearMonth.now();

        ArgumentCaptor<Integer> months =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> years =
                ArgumentCaptor.forClass(Integer.class);

        verify(analyticsService, times(4))
                .getAnalytics(
                        eq(user),
                        months.capture(),
                        years.capture()
                );

        for (int i = 0; i < 4; i++) {

            YearMonth actual = YearMonth.of(
                    years.getAllValues().get(i),
                    months.getAllValues().get(i)
            );

            assertTrue(
                    actual.equals(before)
                            || actual.equals(after)
            );
        }

        verify(userService, times(4))
                .findByEmail(TEST_EMAIL);
    }

    // ==========================================
    // TC-09: CUSTOM REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-09: Support custom reporting periods")
    void shouldSupportCustomReportingPeriod()
            throws Exception {

        mockAnyPeriod();

        for (String path : endpoints()) {

            mockMvc.perform(
                            get(path)
                                    .principal(principal)
                                    .param("month", "6")
                                    .param("year", "2097")
                    )
                    .andExpect(status().isOk());
        }

        verify(analyticsService, times(4))
                .getAnalytics(
                        user,
                        6,
                        2097
                );
    }

    // ==========================================
    // TC-10: PARTIAL REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-10: Support partial month and year parameters")
    void shouldSupportPartialReportingPeriod()
            throws Exception {

        mockAnyPeriod();

        YearMonth before = YearMonth.now();

        for (String path : endpoints()) {

            mockMvc.perform(
                            get(path)
                                    .principal(principal)
                                    .param("month", "3")
                    )
                    .andExpect(status().isOk());

            mockMvc.perform(
                            get(path)
                                    .principal(principal)
                                    .param("year", "2096")
                    )
                    .andExpect(status().isOk());
        }

        YearMonth after = YearMonth.now();

        ArgumentCaptor<Integer> months =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> years =
                ArgumentCaptor.forClass(Integer.class);

        verify(analyticsService, times(8))
                .getAnalytics(
                        eq(user),
                        months.capture(),
                        years.capture()
                );

        for (int i = 0; i < 8; i += 2) {

            assertEquals(
                    3,
                    months.getAllValues().get(i).intValue()
            );

            int defaultYear =
                    years.getAllValues().get(i);

            assertTrue(
                    defaultYear == before.getYear()
                            || defaultYear == after.getYear()
            );

            int defaultMonth =
                    months.getAllValues().get(i + 1);

            assertTrue(
                    defaultMonth == before.getMonthValue()
                            || defaultMonth == after.getMonthValue()
            );

            assertEquals(
                    2096,
                    years.getAllValues().get(i + 1).intValue()
            );
        }
    }

    // ==========================================
    // TC-11: REPORTING PERIOD BOUNDARIES
    // ==========================================

    @Test
    @DisplayName("TC-11: Accept valid month and year boundaries")
    void shouldAcceptReportingPeriodBoundaries()
            throws Exception {

        mockAnyPeriod();

        for (String path : endpoints()) {

            mockMvc.perform(
                            get(path)
                                    .principal(principal)
                                    .param("month", "1")
                                    .param("year", "2000")
                    )
                    .andExpect(status().isOk());

            mockMvc.perform(
                            get(path)
                                    .principal(principal)
                                    .param("month", "12")
                                    .param("year", "2100")
                    )
                    .andExpect(status().isOk());
        }

        verify(analyticsService, times(4))
                .getAnalytics(user, 1, 2000);

        verify(analyticsService, times(4))
                .getAnalytics(user, 12, 2100);

        verifyNoMoreInteractions(analyticsService);
    }

    // ==========================================
    // TC-12: INVALID MONTH
    // ==========================================

    @Test
    @DisplayName("TC-12: Reject invalid reporting months")
    void shouldRejectInvalidMonth()
            throws Exception {

        mockCurrentUser();

        for (String path : endpoints()) {

            for (String month :
                    List.of("0", "-1", "13")) {

                expectApiError(
                        mockMvc.perform(
                                get(path)
                                        .principal(principal)
                                        .param("month", month)
                                        .param("year", "2098")
                        ),
                        400,
                        path
                ).andExpect(jsonPath("$.message")
                        .value(
                                "Month must be between 1 and 12"
                        ));
            }

            expectApiError(
                    mockMvc.perform(
                            get(path)
                                    .principal(principal)
                                    .param("month", "invalid")
                                    .param("year", "2098")
                    ),
                    400,
                    path
            ).andExpect(jsonPath("$.message")
                    .value(
                            "Invalid value for parameter: month"
                    ));
        }

        verify(userService, times(12))
                .findByEmail(TEST_EMAIL);

        verifyNoInteractions(analyticsService);
    }

    // ==========================================
    // TC-13: INVALID YEAR
    // ==========================================

    @Test
    @DisplayName("TC-13: Reject invalid reporting years")
    void shouldRejectInvalidYear()
            throws Exception {

        mockCurrentUser();

        for (String path : endpoints()) {

            for (String year :
                    List.of("1999", "2101", "-1")) {

                expectApiError(
                        mockMvc.perform(
                                get(path)
                                        .principal(principal)
                                        .param("month", "1")
                                        .param("year", year)
                        ),
                        400,
                        path
                ).andExpect(jsonPath("$.message")
                        .value(
                                "Year must be between 2000 and 2100"
                        ));
            }

            expectApiError(
                    mockMvc.perform(
                            get(path)
                                    .principal(principal)
                                    .param("month", "1")
                                    .param("year", "invalid")
                    ),
                    400,
                    path
            ).andExpect(jsonPath("$.message")
                    .value(
                            "Invalid value for parameter: year"
                    ));
        }

        verify(userService, times(12))
                .findByEmail(TEST_EMAIL);

        verifyNoInteractions(analyticsService);
    }

    // ==========================================
    // TC-14: SIX-MONTH FINANCIAL TRENDS
    // ==========================================

    @Test
    @DisplayName("TC-14: Return six-month financial trends")
    void shouldReturnSixMonthTrends()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(
                        periodRequest(BASE_URL + "/trends")
                )

                .andExpect(status().isOk())

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$").isArray())

                .andExpect(jsonPath("$.length()")
                        .value(6))

                .andExpect(jsonPath("$[0].month")
                        .value("Aug 2097"))

                .andExpect(jsonPath("$[5].month")
                        .value("Jan 2098"))

                .andExpect(jsonPath("$[5].income")
                        .value(50000.00))

                .andExpect(jsonPath("$[5].expenses")
                        .value(30000.00))

                .andExpect(jsonPath("$[5].savings")
                        .value(20000.00));

        verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(analyticsService);
    }

    // ==========================================
    // TC-15: TREND STRUCTURE AND ORDERING
    // ==========================================

    @Test
    @DisplayName("TC-15: Verify monthly trend structure and order")
    void shouldReturnOrderedMonthlyTrends()
            throws Exception {

        mockAnalytics();

        ResultActions result = mockMvc.perform(
                        periodRequest(BASE_URL + "/trends")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.length()")
                        .value(6));

        String[] expectedMonths = {
                "Aug 2097",
                "Sep 2097",
                "Oct 2097",
                "Nov 2097",
                "Dec 2097",
                "Jan 2098"
        };

        for (int i = 0; i < 6; i++) {

            String prefix = "$[" + i + "]";

            result

                    .andExpect(jsonPath(prefix + ".month")
                            .value(expectedMonths[i]))

                    .andExpect(jsonPath(prefix + ".income")
                            .value(40000 + i * 2000))

                    .andExpect(jsonPath(prefix + ".expenses")
                            .value(25000 + i * 1000))

                    .andExpect(jsonPath(prefix + ".savings")
                            .value(15000 + i * 1000))

                    .andExpect(jsonPath(prefix + ".user")
                            .doesNotHaveJsonPath());
        }

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.monthlyTrends.length()")
                        .value(6))

                .andExpect(jsonPath("$.monthlyTrends[5].month")
                        .value("Jan 2098"));

        verify(analyticsService, times(2))
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-16: CATEGORY-WISE EXPENSE BREAKDOWN
    // ==========================================

    @Test
    @DisplayName("TC-16: Return category-wise expense breakdown")
    void shouldReturnExpenseBreakdown()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(
                        periodRequest(BASE_URL + "/expenses")
                )

                .andExpect(status().isOk())

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$").isMap())

                .andExpect(jsonPath("$.length()")
                        .value(4))

                .andExpect(jsonPath("$.Food")
                        .value(12000.00))

                .andExpect(jsonPath("$.Travel")
                        .value(8000.00))

                .andExpect(jsonPath("$.Shopping")
                        .value(6000.00))

                .andExpect(jsonPath("$.Bills")
                        .value(4000.00))

                .andExpect(jsonPath("$.totalExpenses")
                        .doesNotHaveJsonPath());

        verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(analyticsService);
    }

    // ==========================================
    // TC-17: CATEGORY-WISE INCOME BREAKDOWN
    // ==========================================

    @Test
    @DisplayName("TC-17: Return income source breakdown")
    void shouldReturnIncomeBreakdown()
            throws Exception {

        mockAnalytics();

        mockMvc.perform(
                        periodRequest(BASE_URL + "/incomes")
                )

                .andExpect(status().isOk())

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$").isMap())

                .andExpect(jsonPath("$.length()")
                        .value(3))

                .andExpect(jsonPath("$.Salary")
                        .value(40000.00))

                .andExpect(jsonPath("$.Freelancing")
                        .value(8000.00))

                .andExpect(jsonPath("$.Investment")
                        .value(2000.00))

                .andExpect(jsonPath("$.totalIncome")
                        .doesNotHaveJsonPath());

        verify(analyticsService)
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(analyticsService);
    }

    // ==========================================
    // TC-18: EMPTY FINANCIAL DATA
    // ==========================================

    @Test
    @DisplayName("TC-18: Handle empty financial data")
    void shouldHandleEmptyFinancialData()
            throws Exception {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(createEmptyAnalytics());

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.totalIncome")
                        .value(0))

                .andExpect(jsonPath("$.totalExpenses")
                        .value(0))

                .andExpect(jsonPath("$.netSavings")
                        .value(0))

                .andExpect(jsonPath("$.savingsRate")
                        .value(0))

                .andExpect(jsonPath("$.averageDailySpending")
                        .value(0))

                .andExpect(jsonPath("$.expenseCount")
                        .value(0))

                .andExpect(jsonPath("$.incomeCount")
                        .value(0))

                .andExpect(jsonPath("$.highestSpendingCategory")
                        .value("No Data"))

                .andExpect(jsonPath("$.highestCategoryAmount")
                        .value(0))

                .andExpect(jsonPath("$.financialStatus")
                        .value("NO_DATA"))

                .andExpect(jsonPath("$.categoryExpenses")
                        .isEmpty())

                .andExpect(jsonPath("$.incomeSources")
                        .isEmpty())

                .andExpect(jsonPath("$.monthlyTrends.length()")
                        .value(6));

        ResultActions trends = mockMvc.perform(
                        periodRequest(BASE_URL + "/trends")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.length()")
                        .value(6));

        for (int i = 0; i < 6; i++) {

            String prefix = "$[" + i + "]";

            trends

                    .andExpect(jsonPath(prefix + ".income")
                            .value(0))

                    .andExpect(jsonPath(prefix + ".expenses")
                            .value(0))

                    .andExpect(jsonPath(prefix + ".savings")
                            .value(0));
        }

        mockMvc.perform(
                        periodRequest(BASE_URL + "/expenses")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$").isMap())

                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(
                        periodRequest(BASE_URL + "/incomes")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$").isMap())

                .andExpect(jsonPath("$").isEmpty());

        verify(analyticsService, times(4))
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-19: SERVICE EXCEPTION HANDLING
    // ==========================================

    @Test
    @DisplayName("TC-19: Handle service exceptions safely")
    void shouldHandleServiceExceptions()
            throws Exception {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        ))

                .thenThrow(
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Invalid analytics request"
                        )
                )

                .thenThrow(
                        new IllegalArgumentException(
                                "Invalid analytics arguments"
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
                );

        expectApiError(
                mockMvc.perform(periodRequest(BASE_URL)),
                400,
                BASE_URL
        ).andExpect(jsonPath("$.message")
                .value("Invalid analytics request"));

        expectApiError(
                mockMvc.perform(
                        periodRequest(BASE_URL + "/trends")
                ),
                400,
                BASE_URL + "/trends"
        );

        String internalError = expectApiError(
                mockMvc.perform(
                        periodRequest(BASE_URL + "/expenses")
                ),
                500,
                BASE_URL + "/expenses"
        ).andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                internalError.contains(
                        "INTERNAL_TEST_DATABASE_DETAILS"
                )
        );

        String unavailableError = expectApiError(
                mockMvc.perform(
                        periodRequest(BASE_URL + "/incomes")
                ),
                503,
                BASE_URL + "/incomes"
        ).andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                unavailableError.contains(
                        "INTERNAL_TEST_SERVICE_DETAILS"
                )
        );

        verify(analyticsService, times(4))
                .getAnalytics(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-20: AUTHENTICATED USER PROTECTION
    // ==========================================

    @Test
    @DisplayName("TC-20: Protect authenticated analytics identity")
    void shouldProtectUserSpecificAnalytics()
            throws Exception {

        mockAnalytics();

        for (String path : endpoints()) {

            mockMvc.perform(
                            maliciousRequest(
                                    periodRequest(path)
                            )
                    )

                    .andExpect(status().isOk());
        }

        InOrder order = inOrder(
                userService,
                analyticsService
        );

        for (int i = 0; i < 4; i++) {

            order.verify(userService)
                    .findByEmail(TEST_EMAIL);

            order.verify(analyticsService)
                    .getAnalytics(
                            user,
                            TEST_MONTH,
                            TEST_YEAR
                    );
        }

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

        verifyNoMoreInteractions(
                userService,
                analyticsService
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
    // HELPER: MOCK ANALYTICS
    // ==========================================

    private void mockAnalytics() {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(analytics);
    }

    // ==========================================
    // HELPER: MOCK ANY VALID PERIOD
    // ==========================================

    private void mockAnyPeriod() {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(analytics);
    }

    // ==========================================
    // HELPER: ANALYTICS ENDPOINTS
    // ==========================================

    private List<String> endpoints() {

        return List.of(
                BASE_URL,
                BASE_URL + "/trends",
                BASE_URL + "/expenses",
                BASE_URL + "/incomes"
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

    private AnalyticsDto createAnalytics(
            String financialStatus
    ) {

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

                financialStatus,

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
    // HELPER: SIX-MONTH TREND FIXTURES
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
    // HELPER: CREATE MONEY VALUE
    // ==========================================

    private BigDecimal money(String amount) {

        return new BigDecimal(amount);
    }

    // ==========================================
    // HELPER: PERIOD REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder periodRequest(
            String path
    ) {

        return get(path)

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
            int expectedStatus,
            String expectedPath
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
                        .value(expectedPath))

                .andExpect(jsonPath("$.validationErrors")
                        .isMap());
    }
}
