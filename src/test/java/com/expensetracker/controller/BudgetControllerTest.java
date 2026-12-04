
package com.expensetracker.controller;

import com.expensetracker.dto.BudgetDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.Budget;
import com.expensetracker.entity.User;
import com.expensetracker.service.BudgetService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.validation.BindingResult;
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
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Budget Controller Tests")
class BudgetControllerTest {

    @Mock
    private BudgetService budgetService;

    @Mock
    private UserService userService;

    @InjectMocks
    private BudgetController budgetController;

    private MockMvc mockMvc;

    private LocalValidatorFactoryBean validator;

    private User user;
    private User anotherUser;
    private Principal principal;

    private static final String TEST_EMAIL =
            "budget-test@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Budget User";

    private static final int TEST_MONTH = 1;

    private static final int TEST_YEAR = 2098;

    private static final String VALIDATION_ERROR =
            "Please enter valid budget details.";

    private static final String DUPLICATE_ERROR =
            "Budget already exists for this category and month.";

    private static final String DATABASE_ERROR =
            "Unable to save budget. A matching budget may already exist.";

    private static final String SUCCESS_REDIRECT =
            "/budgets?month=1&year=2098";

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
                "Another Budget User",
                "another-budget@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        validator = new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        InternalResourceViewResolver viewResolver =
                new InternalResourceViewResolver();

        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(budgetController)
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
    // TC-01: BUDGET DASHBOARD HTTP RESPONSE
    // ==========================================

    @Test
    @DisplayName("TC-01: Display budget dashboard successfully")
    void shouldDisplayBudgetDashboard()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(
                        "userName",
                        "overallBudget",
                        "categoryBudgets",
                        "monthlySpending",
                        "alertCount",
                        "selectedMonth",
                        "selectedYear",
                        "monthLabel"
                ));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-02: CORRECT DASHBOARD VIEW
    // ==========================================

    @Test
    @DisplayName("TC-02: Return correct budget dashboard view")
    void shouldReturnBudgetDashboardView()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(view().name("budgets"))
                .andExpect(forwardedUrl(
                        "/templates/budgets.html"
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
                .findByEmail(anotherUser.getEmail());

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

        when(budgetService.getBudgetSummaries(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(List.of());

        when(budgetService.getMonthlySpending(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(BigDecimal.ZERO);

        MvcResult result = mockMvc.perform(
                        get("/budgets")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("budgets"))
                .andReturn();

        Integer selectedMonth = assertInstanceOf(
                Integer.class,
                result.getModelAndView()
                        .getModel()
                        .get("selectedMonth")
        );

        Integer selectedYear = assertInstanceOf(
                Integer.class,
                result.getModelAndView()
                        .getModel()
                        .get("selectedYear")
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
                result.getModelAndView()
                        .getModel()
                        .get("monthLabel")
        );

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        selectedMonth,
                        selectedYear
                );

        verify(budgetService)
                .getMonthlySpending(
                        user,
                        selectedMonth,
                        selectedYear
                );
    }

    // ==========================================
    // TC-05: CUSTOM MONTH AND YEAR
    // ==========================================

    @Test
    @DisplayName("TC-05: Display selected month and year")
    void shouldDisplaySelectedPeriod()
            throws Exception {

        mockCurrentUser();

        when(budgetService.getBudgetSummaries(
                user,
                6,
                2097
        )).thenReturn(List.of());

        when(budgetService.getMonthlySpending(
                user,
                6,
                2097
        )).thenReturn(new BigDecimal("2500.00"));

        mockMvc.perform(
                        get("/budgets")
                                .principal(principal)
                                .param("month", "6")
                                .param("year", "2097")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("budgets"))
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
                        "monthlySpending",
                        new BigDecimal("2500.00")
                ));

        verify(budgetService)
                .getBudgetSummaries(user, 6, 2097);

        verify(budgetService)
                .getMonthlySpending(user, 6, 2097);

        verifyNoMoreInteractions(budgetService);
    }

    // ==========================================
    // TC-06: INVALID MONTH
    // ==========================================

    @Test
    @DisplayName("TC-06: Reject invalid dashboard month")
    void shouldRejectInvalidMonth()
            throws Exception {

        mockCurrentUser();

        for (String invalidMonth :
                List.of("0", "13", "-1")) {

            mockMvc.perform(
                            get("/budgets")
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

        // Non-numeric month must also be rejected.

        mockMvc.perform(
                        get("/budgets")
                                .principal(principal)
                                .param("month", "invalid")
                                .param("year", "2098")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(budgetService);
    }

    // ==========================================
    // TC-07: INVALID YEAR
    // ==========================================

    @Test
    @DisplayName("TC-07: Reject invalid dashboard year")
    void shouldRejectInvalidYear()
            throws Exception {

        mockCurrentUser();

        for (String invalidYear :
                List.of("1999", "2101", "-1")) {

            mockMvc.perform(
                            get("/budgets")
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

        mockMvc.perform(
                        get("/budgets")
                                .principal(principal)
                                .param("month", "1")
                                .param("year", "invalid")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(budgetService);
    }

    // ==========================================
    // TC-08: OVERALL BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-08: Display overall monthly budget")
    void shouldDisplayOverallBudget()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(result -> {

                    BudgetSummaryDto overall =
                            assertInstanceOf(
                                    BudgetSummaryDto.class,
                                    result.getModelAndView()
                                            .getModel()
                                            .get("overallBudget")
                            );

                    assertEquals(
                            "Overall",
                            overall.category()
                    );

                    assertMoney(
                            "20000.00",
                            overall.budgetAmount()
                    );

                    assertMoney(
                            "17000.00",
                            overall.spentAmount()
                    );

                    assertMoney(
                            "3000.00",
                            overall.remainingAmount()
                    );

                    assertMoney(
                            "85.00",
                            overall.utilization()
                    );

                    assertEquals(
                            "WARNING",
                            overall.status()
                    );

                    assertEquals(
                            TEST_MONTH,
                            overall.month()
                    );

                    assertEquals(
                            TEST_YEAR,
                            overall.year()
                    );
                });
    }

    // ==========================================
    // TC-09: CATEGORY-WISE BUDGETS
    // ==========================================

    @Test
    @DisplayName("TC-09: Display category budgets separately")
    void shouldDisplayCategoryBudgets()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(result -> {

                    List<?> categories = assertInstanceOf(
                            List.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("categoryBudgets")
                    );

                    assertEquals(
                            4,
                            categories.size()
                    );

                    List<BudgetSummaryDto> summaries =
                            categories.stream()
                                    .map(item ->
                                            assertInstanceOf(
                                                    BudgetSummaryDto.class,
                                                    item
                                            )
                                    )
                                    .toList();

                    assertTrue(
                            summaries.stream()
                                    .noneMatch(item ->
                                            "Overall".equals(
                                                    item.category()
                                            )
                                    )
                    );

                    assertEquals(
                            List.of(
                                    "Food",
                                    "Travel",
                                    "Bills",
                                    "Shopping"
                            ),
                            summaries.stream()
                                    .map(
                                            BudgetSummaryDto::category
                                    )
                                    .toList()
                    );

                    BudgetSummaryDto food =
                            summaries.get(0);

                    assertMoney(
                            "5000.00",
                            food.budgetAmount()
                    );

                    assertMoney(
                            "3000.00",
                            food.spentAmount()
                    );

                    assertEquals(
                            "SAFE",
                            food.status()
                    );
                });
    }

    // ==========================================
    // TC-10: BUDGET ALERT COUNT
    // ==========================================

    @Test
    @DisplayName("TC-10: Count warning and exceeded budget alerts")
    void shouldDisplayCorrectAlertCount()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "alertCount",
                        4L
                ))
                .andExpect(result -> {

                    BudgetSummaryDto overall =
                            assertInstanceOf(
                                    BudgetSummaryDto.class,
                                    result.getModelAndView()
                                            .getModel()
                                            .get("overallBudget")
                            );

                    assertEquals(
                            "WARNING",
                            overall.status()
                    );

                    List<?> categories = assertInstanceOf(
                            List.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("categoryBudgets")
                    );

                    List<String> statuses =
                            categories.stream()
                                    .map(item ->
                                            assertInstanceOf(
                                                    BudgetSummaryDto.class,
                                                    item
                                            ).status()
                                    )
                                    .toList();

                    assertEquals(
                            List.of(
                                    "SAFE",
                                    "EXCEEDED",
                                    "LIMIT_REACHED",
                                    "WARNING"
                            ),
                            statuses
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
    // TC-11: MONTHLY SPENDING
    // ==========================================

    @Test
    @DisplayName("TC-11: Display correct monthly spending")
    void shouldDisplayMonthlySpending()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "monthlySpending",
                        new BigDecimal("17000.00")
                ));

        verify(budgetService)
                .getMonthlySpending(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(budgetService, never())
                .getMonthlySpending(
                        eq(anotherUser),
                        anyInt(),
                        anyInt()
                );
    }

    // ==========================================
    // TC-12: EMPTY BUDGET DASHBOARD
    // ==========================================

    @Test
    @DisplayName("TC-12: Display empty budget dashboard")
    void shouldDisplayEmptyBudgetDashboard()
            throws Exception {

        mockDashboardData(
                List.of(),
                BigDecimal.ZERO
        );

        mockMvc.perform(dashboardRequest())
                .andExpect(status().isOk())
                .andExpect(view().name("budgets"))
                .andExpect(model().attribute(
                        "categoryBudgets",
                        List.of()
                ))
                .andExpect(model().attribute(
                        "monthlySpending",
                        BigDecimal.ZERO
                ))
                .andExpect(model().attribute(
                        "alertCount",
                        0L
                ))
                .andExpect(result -> assertNull(
                        result.getModelAndView()
                                .getModel()
                                .get("overallBudget")
                ));
    }

    // ==========================================
    // TC-13: ADD BUDGET FORM
    // ==========================================

    @Test
    @DisplayName("TC-13: Display add budget form with current period")
    void shouldDisplayAddBudgetForm()
            throws Exception {

        YearMonth beforeRequest = YearMonth.now();

        mockMvc.perform(
                        get("/budgets/add")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-budget"))
                .andExpect(model().attributeExists(
                        "budget"
                ))
                .andExpect(forwardedUrl(
                        "/templates/add-budget.html"
                ))
                .andExpect(result -> {

                    BudgetDto budget = assertInstanceOf(
                            BudgetDto.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("budget")
                    );

                    assertNull(budget.getId());

                    assertNull(budget.getCategory());

                    assertNull(budget.getAmount());

                    YearMonth selectedPeriod =
                            YearMonth.of(
                                    budget.getYear(),
                                    budget.getMonth()
                            );

                    assertTrue(
                            selectedPeriod.equals(
                                    beforeRequest
                            )
                            ||
                            selectedPeriod.equals(
                                    YearMonth.now()
                            )
                    );
                });

        verifyNoInteractions(
                budgetService,
                userService
        );
    }

    // ==========================================
    // TC-14: VALID BUDGET SUBMISSION
    // ==========================================

    @Test
    @DisplayName("TC-14: Save valid budget and redirect to selected period")
    void shouldSaveValidBudget()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(validBudgetRequest())
                .andExpect(status().isFound())
                .andExpect(view().name(
                        "redirect:" + SUCCESS_REDIRECT
                ))
                .andExpect(redirectedUrl(
                        SUCCESS_REDIRECT
                ));

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(
                        BudgetDto.class
                );

        verify(budgetService)
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        BudgetDto submitted = captor.getValue();

        assertAll(
                () -> assertNull(
                        submitted.getId()
                ),
                () -> assertEquals(
                        "Food",
                        submitted.getCategory()
                ),
                () -> assertMoney(
                        "5000.75",
                        submitted.getAmount()
                ),
                () -> assertEquals(
                        TEST_MONTH,
                        submitted.getMonth()
                ),
                () -> assertEquals(
                        TEST_YEAR,
                        submitted.getYear()
                )
        );

        verify(budgetService, never())
                .getBudgetById(
                        anyLong(),
                        any(User.class)
                );

        verify(userService)
                .findByEmail(TEST_EMAIL);
    }

    // ==========================================
    // TC-15: INVALID BUDGET AMOUNT
    // ==========================================

    @Test
    @DisplayName("TC-15: Reject invalid budget amounts")
    void shouldRejectInvalidBudgetAmount()
            throws Exception {

        mockCurrentUser();

        for (String invalidAmount :
                List.of("0", "-100", "0.001")) {

            mockMvc.perform(
                            budgetRequest(
                                    "Food",
                                    invalidAmount,
                                    "1",
                                    "2098"
                            )
                    )
                    .andExpect(status().isOk())
                    .andExpect(view().name(
                            "add-budget"
                    ))
                    .andExpect(
                            hasFieldErrorCode(
                                    "budget",
                                    "amount",
                                    "DecimalMin"
                            )
                    )
                    .andExpect(model().attribute(
                            "error",
                            VALIDATION_ERROR
                    ));
        }

        // Invalid precision and scale.

        for (String invalidAmount :
                List.of(
                        "100.123",
                        "1000000000000"
                )) {

            mockMvc.perform(
                            budgetRequest(
                                    "Food",
                                    invalidAmount,
                                    "1",
                                    "2098"
                            )
                    )
                    .andExpect(status().isOk())
                    .andExpect(view().name(
                            "add-budget"
                    ))
                    .andExpect(
                            hasFieldErrorCode(
                                    "budget",
                                    "amount",
                                    "Digits"
                            )
                    );
        }

        // Non-numeric amount.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "invalid",
                                "1",
                                "2098"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-budget"))
                .andExpect(
                        hasFieldErrorCode(
                                "budget",
                                "amount",
                                "typeMismatch"
                        )
                );

        verifyNoInteractions(budgetService);

        // Minimum valid amount.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "0.01",
                                "1",
                                "2098"
                        )
                )
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(
                        SUCCESS_REDIRECT
                ));

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(
                        BudgetDto.class
                );

        verify(budgetService)
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        assertMoney(
                "0.01",
                captor.getValue().getAmount()
        );
    }

    // ==========================================
    // TC-16: CATEGORY AND PERIOD VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-16: Validate category, month, year and required fields")
    void shouldValidateCategoryAndPeriod()
            throws Exception {

        mockCurrentUser();

        // Missing required fields.

        mockMvc.perform(
                        post("/budgets/save")
                                .principal(principal)
                                .contentType(
                                        MediaType.APPLICATION_FORM_URLENCODED
                                )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-budget"))
                .andExpect(
                        model().attributeHasFieldErrors(
                                "budget",
                                "category",
                                "amount",
                                "month",
                                "year"
                        )
                )
                .andExpect(model().attribute(
                        "error",
                        VALIDATION_ERROR
                ));

        // Invalid category.

        mockMvc.perform(
                        budgetRequest(
                                "InvalidCategory",
                                "5000",
                                "1",
                                "2098"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-budget"))
                .andExpect(
                        hasFieldErrorCode(
                                "budget",
                                "category",
                                "Pattern"
                        )
                );

        // Blank category.

        mockMvc.perform(
                        budgetRequest(
                                "",
                                "5000",
                                "1",
                                "2098"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(
                        hasFieldErrorCode(
                                "budget",
                                "category",
                                "NotBlank"
                        )
                );

        // Month below minimum.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "5000",
                                "0",
                                "2098"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(
                        hasFieldErrorCode(
                                "budget",
                                "month",
                                "Min"
                        )
                );

        // Month above maximum.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "5000",
                                "13",
                                "2098"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(
                        hasFieldErrorCode(
                                "budget",
                                "month",
                                "Max"
                        )
                );

        // Year below minimum.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "5000",
                                "1",
                                "1999"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(
                        hasFieldErrorCode(
                                "budget",
                                "year",
                                "Min"
                        )
                );

        // Year above maximum.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "5000",
                                "1",
                                "2101"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(
                        hasFieldErrorCode(
                                "budget",
                                "year",
                                "Max"
                        )
                );

        verifyNoInteractions(budgetService);

        // Valid minimum period.

        mockMvc.perform(
                        budgetRequest(
                                "Overall",
                                "10000",
                                "1",
                                "2000"
                        )
                )
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(
                        "/budgets?month=1&year=2000"
                ));

        // Valid maximum period.

        mockMvc.perform(
                        budgetRequest(
                                "Other",
                                "10000",
                                "12",
                                "2100"
                        )
                )
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(
                        "/budgets?month=12&year=2100"
                ));

        verify(budgetService, times(2))
                .saveBudget(
                        any(BudgetDto.class),
                        eq(user)
                );
    }

    // ==========================================
    // TC-17: DUPLICATE BUDGET HANDLING
    // ==========================================

    @Test
    @DisplayName("TC-17: Handle duplicate budgets and database exceptions")
    void shouldHandleDuplicateBudget()
            throws Exception {

        mockCurrentUser();

        when(budgetService.saveBudget(
                any(BudgetDto.class),
                eq(user)
        )).thenThrow(
                new IllegalArgumentException(
                        DUPLICATE_ERROR
                ),
                new DataIntegrityViolationException(
                        "Internal database constraint violation"
                )
        );

        // Duplicate detected by service.

        mockMvc.perform(validBudgetRequest())
                .andExpect(status().isOk())
                .andExpect(view().name("add-budget"))
                .andExpect(model().attribute(
                        "error",
                        DUPLICATE_ERROR
                ))
                .andExpect(
                        model().attributeHasNoErrors(
                                "budget"
                        )
                );

        // Duplicate detected by database constraint.

        mockMvc.perform(validBudgetRequest())
                .andExpect(status().isOk())
                .andExpect(view().name("add-budget"))
                .andExpect(model().attribute(
                        "error",
                        DATABASE_ERROR
                ))
                .andExpect(
                        model().attributeHasNoErrors(
                                "budget"
                        )
                )
                .andExpect(result -> {

                    Object error =
                            result.getModelAndView()
                                    .getModel()
                                    .get("error");

                    assertNotNull(error);

                    assertFalse(
                            error.toString().contains(
                                    "Internal database constraint"
                            )
                    );
                });

        verify(budgetService, times(2))
                .saveBudget(
                        any(BudgetDto.class),
                        eq(user)
                );

        verify(budgetService, never())
                .getBudgetById(
                        anyLong(),
                        any(User.class)
                );
    }

    // ==========================================
    // TC-18: EDIT AND UPDATE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-18: Edit and update owned budget securely")
    void shouldEditAndUpdateBudget()
            throws Exception {

        mockCurrentUser();

        BudgetDto existingDto = createBudgetDto(
                100L,
                "Food",
                "5000.00",
                TEST_MONTH,
                TEST_YEAR
        );

        Budget existingBudget = createBudget(
                100L,
                user,
                "Food",
                "5000.00",
                TEST_MONTH,
                TEST_YEAR
        );

        when(budgetService.getBudgetDto(
                100L,
                user
        )).thenReturn(existingDto);

        when(budgetService.getBudgetById(
                100L,
                user
        )).thenReturn(existingBudget);

        // Display edit form.

        mockMvc.perform(
                        get("/budgets/edit/100")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("edit-budget"))
                .andExpect(model().attribute(
                        "budget",
                        existingDto
                ))
                .andExpect(forwardedUrl(
                        "/templates/edit-budget.html"
                ));

        // Submit valid update.

        mockMvc.perform(
                        budgetRequest(
                                "Shopping",
                                "7500.50",
                                "2",
                                "2098"
                        ).param("id", "100")
                )
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(
                        "/budgets?month=2&year=2098"
                ));

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(
                        BudgetDto.class
                );

        InOrder order = inOrder(budgetService);

        order.verify(budgetService)
                .getBudgetDto(100L, user);

        // Ownership must be checked before saving.

        order.verify(budgetService)
                .getBudgetById(100L, user);

        order.verify(budgetService)
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        BudgetDto submitted = captor.getValue();

        assertAll(
                () -> assertEquals(
                        100L,
                        submitted.getId()
                ),
                () -> assertEquals(
                        "Shopping",
                        submitted.getCategory()
                ),
                () -> assertMoney(
                        "7500.50",
                        submitted.getAmount()
                ),
                () -> assertEquals(
                        2,
                        submitted.getMonth()
                ),
                () -> assertEquals(
                        2098,
                        submitted.getYear()
                )
        );

        // Invalid edit must return edit-budget.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "-500",
                                "1",
                                "2098"
                        ).param("id", "100")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("edit-budget"))
                .andExpect(
                        model().attributeHasFieldErrors(
                                "budget",
                                "amount"
                        )
                )
                .andExpect(model().attribute(
                        "error",
                        VALIDATION_ERROR
                ));

        verify(budgetService, times(2))
                .getBudgetById(100L, user);

        verify(budgetService, times(1))
                .saveBudget(
                        any(BudgetDto.class),
                        eq(user)
                );
    }

    // ==========================================
    // TC-19: DELETE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-19: Delete owned budget and preserve selected period")
    void shouldDeleteBudgetSuccessfully()
            throws Exception {

        mockCurrentUser();

        BudgetDto existing = createBudgetDto(
                100L,
                "Travel",
                "3000.00",
                7,
                2097
        );

        when(budgetService.getBudgetDto(
                100L,
                user
        )).thenReturn(existing);

        mockMvc.perform(
                        post("/budgets/delete/100")
                                .principal(principal)
                )
                .andExpect(status().isFound())
                .andExpect(view().name(
                        "redirect:/budgets?month=7&year=2097"
                ))
                .andExpect(redirectedUrl(
                        "/budgets?month=7&year=2097"
                ));

        InOrder order = inOrder(budgetService);

        order.verify(budgetService)
                .getBudgetDto(100L, user);

        order.verify(budgetService)
                .deleteBudget(100L, user);

        verify(budgetService, never())
                .deleteBudget(
                        100L,
                        anotherUser
                );

        verifyNoMoreInteractions(budgetService);
    }

    // ==========================================
    // TC-20: OWNERSHIP PROTECTION
    // ==========================================

    @Test
    @DisplayName("TC-20: Reject unauthorized access and ownership manipulation")
    void shouldProtectBudgetOwnership()
            throws Exception {

        mockCurrentUser();

        Long unauthorizedId = 999L;

        when(budgetService.getBudgetDto(
                unauthorizedId,
                user
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Budget not found"
                )
        );

        when(budgetService.getBudgetById(
                unauthorizedId,
                user
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Budget not found"
                )
        );

        // Unauthorized edit.

        mockMvc.perform(
                        get("/budgets/edit/999")
                                .principal(principal)
                )
                .andExpect(status().isNotFound());

        // Unauthorized update.

        mockMvc.perform(
                        validBudgetRequest()
                                .param("id", "999")
                )
                .andExpect(status().isNotFound());

        // Unauthorized update with invalid data.

        mockMvc.perform(
                        budgetRequest(
                                "Food",
                                "-500",
                                "1",
                                "2098"
                        ).param("id", "999")
                )
                .andExpect(status().isNotFound());

        // Unauthorized delete.

        mockMvc.perform(
                        post("/budgets/delete/999")
                                .principal(principal)
                )
                .andExpect(status().isNotFound());

        verify(budgetService, times(2))
                .getBudgetDto(
                        unauthorizedId,
                        user
                );

        verify(budgetService, times(2))
                .getBudgetById(
                        unauthorizedId,
                        user
                );

        verify(budgetService, never())
                .deleteBudget(
                        anyLong(),
                        any(User.class)
                );

        verify(budgetService, never())
                .saveBudget(
                        any(BudgetDto.class),
                        any(User.class)
                );

        // Attempt to manipulate ownership through
        // unexpected request parameters.

        mockMvc.perform(
                        validBudgetRequest()
                                .param(
                                        "userId",
                                        anotherUser.getId()
                                                .toString()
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
                                        "user.role",
                                        "ROLE_ADMIN"
                                )
                )
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(
                        SUCCESS_REDIRECT
                ));

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(
                        BudgetDto.class
                );

        verify(budgetService)
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        BudgetDto submitted = captor.getValue();

        assertNull(submitted.getId());

        assertEquals(
                "Food",
                submitted.getCategory()
        );

        assertMoney(
                "5000.75",
                submitted.getAmount()
        );

        verify(userService, times(5))
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

        verify(budgetService, never())
                .saveBudget(
                        any(BudgetDto.class),
                        eq(anotherUser)
                );

        verifyNoMoreInteractions(budgetService);
    }

    // ==========================================
    // HELPER: MOCK CURRENT USER
    // ==========================================

    private void mockCurrentUser() {

        when(userService.findByEmail(TEST_EMAIL))
                .thenReturn(user);
    }

    // ==========================================
    // HELPER: DEFAULT DASHBOARD DATA
    // ==========================================

    private void mockDashboardData() {

        BudgetSummaryDto overall =
                createBudgetSummary(
                        1L,
                        "Overall",
                        "20000.00",
                        "17000.00",
                        "WARNING"
                );

        BudgetSummaryDto food =
                createBudgetSummary(
                        2L,
                        "Food",
                        "5000.00",
                        "3000.00",
                        "SAFE"
                );

        BudgetSummaryDto travel =
                createBudgetSummary(
                        3L,
                        "Travel",
                        "3000.00",
                        "3500.00",
                        "EXCEEDED"
                );

        BudgetSummaryDto bills =
                createBudgetSummary(
                        4L,
                        "Bills",
                        "4000.00",
                        "4000.00",
                        "LIMIT_REACHED"
                );

        BudgetSummaryDto shopping =
                createBudgetSummary(
                        5L,
                        "Shopping",
                        "5000.00",
                        "4500.00",
                        "WARNING"
                );

        mockDashboardData(
                List.of(
                        overall,
                        food,
                        travel,
                        bills,
                        shopping
                ),
                new BigDecimal("17000.00")
        );
    }

    // ==========================================
    // HELPER: PARAMETERIZED DASHBOARD DATA
    // NO DUPLICATE STUBBING
    // ==========================================

    private void mockDashboardData(
            List<BudgetSummaryDto> summaries,
            BigDecimal monthlySpending
    ) {

        mockCurrentUser();

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(summaries);

        when(budgetService.getMonthlySpending(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(monthlySpending);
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
        result.setPassword("test-encoded-password");
        result.setRole("ROLE_USER");

        return result;
    }

    // ==========================================
    // HELPER: CREATE BUDGET DTO
    // ==========================================

    private BudgetDto createBudgetDto(
            Long id,
            String category,
            String amount,
            int month,
            int year
    ) {

        BudgetDto budget = new BudgetDto();

        budget.setId(id);
        budget.setCategory(category);
        budget.setAmount(new BigDecimal(amount));
        budget.setMonth(month);
        budget.setYear(year);

        return budget;
    }

    // ==========================================
    // HELPER: CREATE BUDGET ENTITY
    // ==========================================

    private Budget createBudget(
            Long id,
            User owner,
            String category,
            String amount,
            int month,
            int year
    ) {

        Budget budget = new Budget();

        budget.setId(id);
        budget.setCategory(category);
        budget.setAmount(new BigDecimal(amount));
        budget.setMonth(month);
        budget.setYear(year);
        budget.setUser(owner);

        return budget;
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
                new BigDecimal(budgetAmount);

        BigDecimal spent =
                new BigDecimal(spentAmount);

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
    // HELPER: DASHBOARD REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder dashboardRequest() {

        return get("/budgets")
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
    // HELPER: BUILD BUDGET REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder budgetRequest(
            String category,
            String amount,
            String month,
            String year
    ) {

        return post("/budgets/save")
                .principal(principal)
                .contentType(
                        MediaType.APPLICATION_FORM_URLENCODED
                )
                .param("category", category)
                .param("amount", amount)
                .param("month", month)
                .param("year", year);
    }

    // ==========================================
    // HELPER: VALID BUDGET REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder validBudgetRequest() {

        return budgetRequest(
                "Food",
                "5000.75",
                String.valueOf(TEST_MONTH),
                String.valueOf(TEST_YEAR)
        );
    }

    // ==========================================
    // HELPER: ASSERT FINANCIAL AMOUNTS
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


    // Order-independent validation error assertion.

    private ResultMatcher hasFieldErrorCode(
            String attribute,
            String field,
            String expectedCode
    ) {

        return result -> {

            assertNotNull(result.getModelAndView());

            BindingResult binding = assertInstanceOf(
                    BindingResult.class,
                    result.getModelAndView()
                            .getModel()
                            .get(
                                    BindingResult.MODEL_KEY_PREFIX
                                            + attribute
                            )
            );

            assertTrue(
                    binding.getFieldErrors(field)
                            .stream()
                            .anyMatch(error ->
                                    expectedCode.equals(
                                            error.getCode()
                                    )
                            ),
                    () -> "Expected validation code: "
                            + expectedCode
                            + ", field: "
                            + field
                            + ", actual errors: "
                            + binding.getFieldErrors(field)
            );
        };
    }

}
