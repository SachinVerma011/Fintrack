
package com.expensetracker.controller;

import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.UserService;
import com.expensetracker.service.IncomeService;
import com.expensetracker.service.BudgetService;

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

import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.LocalDate;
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
@DisplayName("FinTrack Expense Controller Tests")
class ExpenseControllerTest {

    @Mock
    private ExpenseService expenseService;

    @Mock
    private UserService userService;

    @Mock
    private IncomeService incomeService;

    @Mock
    private BudgetService budgetService;

    @InjectMocks
    private ExpenseController expenseController;

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    private User user;
    private User anotherUser;
    private Principal principal;

    private static final String TEST_EMAIL =
            "expense-test@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Expense User";

    private static final LocalDate TEST_DATE =
            LocalDate.of(2098, 1, 15);

    private static final String VALIDATION_ERROR =
            "Please enter valid expense details.";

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
                "Another FinTrack User",
                "another-expense@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        InternalResourceViewResolver viewResolver =
                new InternalResourceViewResolver();

        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(expenseController)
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
    // TC-01: DASHBOARD HTTP RESPONSE
    // ==========================================

    @Test
    @DisplayName("TC-01: Display dashboard successfully")
    void shouldDisplayDashboard() throws Exception {

        mockDashboardData();

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(
                        "userName",
                        "expenses",
                        "totalExpenses",
                        "expenseCount",
                        "categoryExpenses",
                        "totalIncome",
                        "netSavings",
                        "savingsRate",
                        "incomeCount",
                        "budgetAlerts",
                        "budgetAlertCount",
                        "currentMonthLabel",
                        "monthlySpending"
                ));

        verify(userService).findByEmail(TEST_EMAIL);
    }

    // ==========================================
    // TC-02: DASHBOARD VIEW
    // ==========================================

    @Test
    @DisplayName("TC-02: Return correct dashboard view")
    void shouldReturnDashboardView() throws Exception {

        mockDashboardData();

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(forwardedUrl(
                        "/templates/index.html"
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

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "userName",
                        TEST_NAME
                ));

        verify(userService).findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());
    }

    // ==========================================
    // TC-04: EXPENSE LIST
    // ==========================================

    @Test
    @DisplayName("TC-04: Display user-specific expense list")
    void shouldDisplayUserExpenseList()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(result -> {

                    List<?> expenses = assertInstanceOf(
                            List.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("expenses")
                    );

                    assertEquals(2, expenses.size());

                    Expense first = assertInstanceOf(
                            Expense.class,
                            expenses.get(0)
                    );

                    Expense second = assertInstanceOf(
                            Expense.class,
                            expenses.get(1)
                    );

                    assertEquals(
                            "Food Expense",
                            first.getTitle()
                    );

                    assertEquals(
                            "Travel Expense",
                            second.getTitle()
                    );

                    assertEquals(
                            user.getId(),
                            first.getUser().getId()
                    );

                    assertEquals(
                            user.getId(),
                            second.getUser().getId()
                    );
                });

        verify(expenseService).getAllExpenses(user);

        verify(expenseService, never())
                .getAllExpenses(anotherUser);
    }

    // ==========================================
    // TC-05: TOTAL EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-05: Display total expense amount")
    void shouldDisplayTotalExpenses()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(result -> {

                    BigDecimal total = assertInstanceOf(
                            BigDecimal.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("totalExpenses")
                    );

                    assertMoney("3500.00", total);
                });

        verify(expenseService).getTotalExpenses(user);
    }

    // ==========================================
    // TC-06: EXPENSE COUNT
    // ==========================================

    @Test
    @DisplayName("TC-06: Display correct expense count")
    void shouldDisplayExpenseCount()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "expenseCount",
                        2L
                ));

        verify(expenseService).getExpenseCount(user);
    }

    // ==========================================
    // TC-07: CATEGORY-WISE EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-07: Display category-wise expenses")
    void shouldDisplayCategoryWiseExpenses()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(result -> {

                    Map<?, ?> categories =
                            assertInstanceOf(
                                    Map.class,
                                    result.getModelAndView()
                                            .getModel()
                                            .get("categoryExpenses")
                            );

                    assertEquals(2, categories.size());

                    assertMoney(
                            "2000",
                            assertInstanceOf(
                                    BigDecimal.class,
                                    categories.get("Food")
                            )
                    );

                    assertMoney(
                            "1500",
                            assertInstanceOf(
                                    BigDecimal.class,
                                    categories.get("Travel")
                            )
                    );
                });

        verify(expenseService)
                .getCategoryWiseExpenses(user);
    }

    // ==========================================
    // TC-08: INCOME AND SAVINGS SUMMARY
    // ==========================================

    @Test
    @DisplayName("TC-08: Display income and savings summary")
    void shouldDisplayIncomeAndSavingsSummary()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "totalIncome",
                        new BigDecimal("50000.00")
                ))
                .andExpect(model().attribute(
                        "netSavings",
                        new BigDecimal("46500.00")
                ))
                .andExpect(model().attribute(
                        "savingsRate",
                        new BigDecimal("93.00")
                ))
                .andExpect(model().attribute(
                        "incomeCount",
                        1L
                ));

        verify(incomeService).getTotalIncome(user);
        verify(incomeService).getNetSavings(user);
        verify(incomeService).getSavingsRate(user);
        verify(incomeService).getIncomeCount(user);
    }

    // ==========================================
    // TC-09: MONTHLY BUDGET AND ALERTS
    // CORRECTED: NO DUPLICATE STUBBING
    // ==========================================

    @Test
    @DisplayName("TC-09: Display monthly budget and alerts")
    void shouldDisplayMonthlyBudgetAndAlerts()
            throws Exception {

        YearMonth beforeRequest = YearMonth.now();

        BudgetSummaryDto overall = createBudgetSummary(
                1L,
                "Overall",
                "5000",
                "3500",
                "SAFE",
                beforeRequest
        );

        BudgetSummaryDto food = createBudgetSummary(
                2L,
                "Food",
                "2500",
                "2000",
                "WARNING",
                beforeRequest
        );

        BudgetSummaryDto travel = createBudgetSummary(
                3L,
                "Travel",
                "1000",
                "1500",
                "EXCEEDED",
                beforeRequest
        );

        BudgetSummaryDto bills = createBudgetSummary(
                4L,
                "Bills",
                "500",
                "500",
                "LIMIT_REACHED",
                beforeRequest
        );

        // Configure dashboard mocks only once.

        mockDashboardData(
                List.of(overall, food, travel, bills)
        );

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "overallBudget",
                        overall
                ))
                .andExpect(model().attribute(
                        "budgetAlerts",
                        List.of(food, travel, bills)
                ))
                .andExpect(model().attribute(
                        "budgetAlertCount",
                        3
                ))
                .andExpect(model().attribute(
                        "monthlySpending",
                        new BigDecimal("3500.00")
                ))
                .andExpect(result -> {

                    String monthLabel = assertInstanceOf(
                            String.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("currentMonthLabel")
                    );

                    DateTimeFormatter formatter =
                            DateTimeFormatter.ofPattern(
                                    "MMMM yyyy",
                                    Locale.ENGLISH
                            );

                    assertTrue(
                            monthLabel.equals(
                                    beforeRequest.format(formatter)
                            )
                            ||
                            monthLabel.equals(
                                    YearMonth.now().format(formatter)
                            )
                    );
                });

        ArgumentCaptor<Integer> monthCaptor =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> yearCaptor =
                ArgumentCaptor.forClass(Integer.class);

        verify(budgetService).getBudgetSummaries(
                eq(user),
                monthCaptor.capture(),
                yearCaptor.capture()
        );

        YearMonth requestedPeriod = YearMonth.of(
                yearCaptor.getValue(),
                monthCaptor.getValue()
        );

        assertTrue(
                requestedPeriod.equals(beforeRequest)
                ||
                requestedPeriod.equals(YearMonth.now())
        );

        verify(budgetService).getMonthlySpending(
                user,
                requestedPeriod.getMonthValue(),
                requestedPeriod.getYear()
        );
    }

    // ==========================================
    // TC-10: EMPTY FINANCIAL DASHBOARD
    // ==========================================

    @Test
    @DisplayName("TC-10: Display empty financial dashboard")
    void shouldDisplayEmptyDashboard()
            throws Exception {

        mockCurrentUser();

        when(expenseService.getAllExpenses(user))
                .thenReturn(List.of());

        when(expenseService.getTotalExpenses(user))
                .thenReturn(BigDecimal.ZERO);

        when(expenseService.getExpenseCount(user))
                .thenReturn(0L);

        when(expenseService.getCategoryWiseExpenses(user))
                .thenReturn(Map.of());

        when(incomeService.getTotalIncome(user))
                .thenReturn(BigDecimal.ZERO);

        when(incomeService.getNetSavings(user))
                .thenReturn(BigDecimal.ZERO);

        when(incomeService.getSavingsRate(user))
                .thenReturn(BigDecimal.ZERO);

        when(incomeService.getIncomeCount(user))
                .thenReturn(0L);

        when(budgetService.getBudgetSummaries(
                eq(user), anyInt(), anyInt()
        )).thenReturn(List.of());

        when(budgetService.getMonthlySpending(
                eq(user), anyInt(), anyInt()
        )).thenReturn(BigDecimal.ZERO);

        mockMvc.perform(get("/").principal(principal))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute(
                        "expenses", List.of()
                ))
                .andExpect(model().attribute(
                        "totalExpenses", BigDecimal.ZERO
                ))
                .andExpect(model().attribute(
                        "expenseCount", 0L
                ))
                .andExpect(model().attribute(
                        "categoryExpenses", Map.of()
                ))
                .andExpect(model().attribute(
                        "totalIncome", BigDecimal.ZERO
                ))
                .andExpect(model().attribute(
                        "netSavings", BigDecimal.ZERO
                ))
                .andExpect(model().attribute(
                        "savingsRate", BigDecimal.ZERO
                ))
                .andExpect(model().attribute(
                        "incomeCount", 0L
                ))
                .andExpect(model().attribute(
                        "budgetAlerts", List.of()
                ))
                .andExpect(model().attribute(
                        "budgetAlertCount", 0
                ))
                .andExpect(model().attribute(
                        "monthlySpending", BigDecimal.ZERO
                ))
                .andExpect(result -> assertNull(
                        result.getModelAndView()
                                .getModel()
                                .get("overallBudget")
                ));
    }

    // ==========================================
    // TC-11: ADD EXPENSE FORM
    // ==========================================

    @Test
    @DisplayName("TC-11: Display add expense form")
    void shouldDisplayAddExpenseForm()
            throws Exception {

        LocalDate beforeRequest = LocalDate.now();

        mockMvc.perform(
                        get("/expenses/add")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-expense"))
                .andExpect(model().attributeExists("expense"))
                .andExpect(forwardedUrl(
                        "/templates/add-expense.html"
                ))
                .andExpect(result -> {

                    Expense expense = assertInstanceOf(
                            Expense.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("expense")
                    );

                    assertNull(expense.getId());
                    assertNull(expense.getTitle());
                    assertNull(expense.getAmount());
                    assertNull(expense.getUser());

                    assertTrue(
                            beforeRequest.equals(expense.getDate())
                            ||
                            LocalDate.now().equals(expense.getDate())
                    );
                });

        verifyNoInteractions(
                expenseService,
                userService,
                incomeService,
                budgetService
        );
    }

    // ==========================================
    // TC-12: VALID EXPENSE SUBMISSION
    // ==========================================

    @Test
    @DisplayName("TC-12: Save valid expense successfully")
    void shouldSaveValidExpense()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(validExpenseRequest())
                .andExpect(status().isFound())
                .andExpect(view().name("redirect:/"))
                .andExpect(redirectedUrl("/"));

        ArgumentCaptor<Expense> captor =
                ArgumentCaptor.forClass(Expense.class);

        verify(expenseService).saveExpense(
                captor.capture(),
                eq(user)
        );

        Expense submitted = captor.getValue();

        assertAll(
                () -> assertNull(submitted.getId()),
                () -> assertEquals(
                        "Grocery Shopping",
                        submitted.getTitle()
                ),
                () -> assertMoney(
                        "1500.75",
                        submitted.getAmount()
                ),
                () -> assertEquals(
                        "Food",
                        submitted.getCategory()
                ),
                () -> assertEquals(
                        TEST_DATE,
                        submitted.getDate()
                ),
                () -> assertEquals(
                        "UPI",
                        submitted.getPaymentMethod()
                )
        );

        verify(expenseService, never())
                .getExpenseById(anyLong(), any(User.class));
    }

    // ==========================================
    // TC-13: INVALID EXPENSE TITLE
    // ==========================================

    @Test
    @DisplayName("TC-13: Reject invalid expense title")
    void shouldRejectInvalidExpenseTitle()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(expenseRequest(
                        "",
                        "1500",
                        "Food",
                        TEST_DATE.toString(),
                        "UPI"
                ))
                .andExpect(status().isOk())
                .andExpect(view().name("add-expense"))
                .andExpect(model().attributeHasFieldErrorCode(
                        "expense", "title", "NotBlank"
                ))
                .andExpect(model().attribute(
                        "error", VALIDATION_ERROR
                ));

        mockMvc.perform(expenseRequest(
                        "A".repeat(151),
                        "1500",
                        "Food",
                        TEST_DATE.toString(),
                        "UPI"
                ))
                .andExpect(status().isOk())
                .andExpect(view().name("add-expense"))
                .andExpect(model().attributeHasFieldErrorCode(
                        "expense", "title", "Size"
                ));

        verifyNoInteractions(expenseService);
    }

    // ==========================================
    // TC-14: INVALID EXPENSE AMOUNT
    // ==========================================

    @Test
    @DisplayName("TC-14: Reject invalid expense amounts")
    void shouldRejectInvalidExpenseAmount()
            throws Exception {

        mockCurrentUser();

        for (String invalidAmount : List.of("0", "-100")) {

            mockMvc.perform(expenseRequest(
                            "Test Expense",
                            invalidAmount,
                            "Food",
                            TEST_DATE.toString(),
                            "UPI"
                    ))
                    .andExpect(status().isOk())
                    .andExpect(view().name("add-expense"))
                    .andExpect(model().attributeHasFieldErrorCode(
                            "expense", "amount", "DecimalMin"
                    ));
        }

        for (String invalidAmount :
                List.of("100.123", "1000000000000")) {

            mockMvc.perform(expenseRequest(
                            "Test Expense",
                            invalidAmount,
                            "Food",
                            TEST_DATE.toString(),
                            "UPI"
                    ))
                    .andExpect(status().isOk())
                    .andExpect(view().name("add-expense"))
                    .andExpect(model().attributeHasFieldErrorCode(
                            "expense", "amount", "Digits"
                    ));
        }

        mockMvc.perform(expenseRequest(
                        "Test Expense",
                        "invalid",
                        "Food",
                        TEST_DATE.toString(),
                        "UPI"
                ))
                .andExpect(status().isOk())
                .andExpect(view().name("add-expense"))
                .andExpect(model().attributeHasFieldErrorCode(
                        "expense", "amount", "typeMismatch"
                ));

        verifyNoInteractions(expenseService);
    }

    // ==========================================
    // TC-15: MISSING REQUIRED FIELDS
    // ==========================================

    @Test
    @DisplayName("TC-15: Reject missing required fields")
    void shouldRejectMissingRequiredFields()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(
                        post("/expenses/save")
                                .principal(principal)
                                .contentType(
                                        "application/x-www-form-urlencoded"
                                )
                                .param("title", "Test Expense")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-expense"))
                .andExpect(model().attributeHasFieldErrors(
                        "expense",
                        "amount",
                        "category",
                        "date",
                        "paymentMethod"
                ))
                .andExpect(model().attribute(
                        "error", VALIDATION_ERROR
                ));

        verifyNoInteractions(expenseService);
    }

    // ==========================================
    // TC-16: EDIT EXPENSE FORM
    // ==========================================

    @Test
    @DisplayName("TC-16: Display edit form for owned expense")
    void shouldDisplayEditExpenseForm()
            throws Exception {

        mockCurrentUser();

        Expense existing = createExpense(
                100L,
                user,
                "Existing Expense",
                "2000",
                "Food"
        );

        when(expenseService.getExpenseById(100L, user))
                .thenReturn(existing);

        mockMvc.perform(
                        get("/expenses/edit/100")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("edit-expense"))
                .andExpect(model().attribute(
                        "expense", existing
                ))
                .andExpect(forwardedUrl(
                        "/templates/edit-expense.html"
                ));

        verify(expenseService)
                .getExpenseById(100L, user);

        verifyNoMoreInteractions(expenseService);
    }

    // ==========================================
    // TC-17: UPDATE EXISTING EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-17: Update owned expense and reject invalid edit")
    void shouldUpdateExistingExpense()
            throws Exception {

        mockCurrentUser();

        Expense existing = createExpense(
                100L,
                user,
                "Original Expense",
                "1000",
                "Food"
        );

        when(expenseService.getExpenseById(100L, user))
                .thenReturn(existing);

        mockMvc.perform(expenseRequest(
                        "Updated Expense",
                        "2500.75",
                        "Shopping",
                        TEST_DATE.toString(),
                        "Cash"
                ).param("id", "100"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"));

        ArgumentCaptor<Expense> captor =
                ArgumentCaptor.forClass(Expense.class);

        InOrder order = inOrder(expenseService);

        order.verify(expenseService)
                .getExpenseById(100L, user);

        order.verify(expenseService)
                .saveExpense(captor.capture(), eq(user));

        Expense submitted = captor.getValue();

        assertEquals(100L, submitted.getId());

        assertEquals(
                "Updated Expense",
                submitted.getTitle()
        );

        assertMoney("2500.75", submitted.getAmount());

        assertEquals(
                "Shopping",
                submitted.getCategory()
        );

        assertEquals(
                "Cash",
                submitted.getPaymentMethod()
        );

        mockMvc.perform(expenseRequest(
                        "",
                        "2500.75",
                        "Shopping",
                        TEST_DATE.toString(),
                        "Cash"
                ).param("id", "100"))
                .andExpect(status().isOk())
                .andExpect(view().name("edit-expense"))
                .andExpect(model().attributeHasFieldErrors(
                        "expense", "title"
                ))
                .andExpect(model().attribute(
                        "error", VALIDATION_ERROR
                ));

        verify(expenseService, times(2))
                .getExpenseById(100L, user);

        verify(expenseService, times(1))
                .saveExpense(any(Expense.class), eq(user));
    }

    // ==========================================
    // TC-18: DELETE EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-18: Delete owned expense successfully")
    void shouldDeleteExpenseSuccessfully()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(
                        post("/expenses/delete/100")
                                .principal(principal)
                )
                .andExpect(status().isFound())
                .andExpect(view().name("redirect:/"))
                .andExpect(redirectedUrl("/"));

        verify(expenseService)
                .deleteExpense(100L, user);

        verifyNoMoreInteractions(expenseService);

        verifyNoInteractions(
                incomeService,
                budgetService
        );
    }

    // ==========================================
    // TC-19: UNAUTHORIZED EXPENSE ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-19: Reject unauthorized expense operations")
    void shouldRejectUnauthorizedExpenseAccess()
            throws Exception {

        mockCurrentUser();

        Long unauthorizedId = 999L;

        when(expenseService.getExpenseById(
                unauthorizedId, user
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Expense not found"
                )
        );

        doThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Expense not found"
                )
        ).when(expenseService)
                .deleteExpense(unauthorizedId, user);

        mockMvc.perform(
                        get("/expenses/edit/999")
                                .principal(principal)
                )
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        validExpenseRequest()
                                .param("id", "999")
                )
                .andExpect(status().isNotFound());

        mockMvc.perform(expenseRequest(
                        "",
                        "1500",
                        "Food",
                        TEST_DATE.toString(),
                        "UPI"
                ).param("id", "999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        post("/expenses/delete/999")
                                .principal(principal)
                )
                .andExpect(status().isNotFound());

        verify(expenseService, times(3))
                .getExpenseById(unauthorizedId, user);

        verify(expenseService)
                .deleteExpense(unauthorizedId, user);

        verify(expenseService, never())
                .saveExpense(
                        any(Expense.class),
                        any(User.class)
                );
    }

    // ==========================================
    // TC-20: MASS ASSIGNMENT PROTECTION
    // ==========================================

    @Test
    @DisplayName("TC-20: Prevent user ownership manipulation")
    void shouldPreventUserOwnershipManipulation()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(
                        validExpenseRequest()
                                .param(
                                        "user.id",
                                        anotherUser.getId().toString()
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
                .andExpect(redirectedUrl("/"));

        ArgumentCaptor<Expense> captor =
                ArgumentCaptor.forClass(Expense.class);

        verify(expenseService).saveExpense(
                captor.capture(),
                eq(user)
        );

        Expense submitted = captor.getValue();

        assertNull(
                submitted.getUser(),
                "Client must not assign expense ownership"
        );

        assertEquals(
                "Grocery Shopping",
                submitted.getTitle()
        );

        assertMoney("1500.75", submitted.getAmount());

        verify(userService).findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());

        verify(expenseService, never())
                .saveExpense(
                        any(Expense.class),
                        eq(anotherUser)
                );

        verifyNoMoreInteractions(expenseService);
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

        mockDashboardData(List.of());
    }

    // ==========================================
    // HELPER: PARAMETERIZED DASHBOARD DATA
    // CORRECTED: BUDGET STUB CONFIGURED ONCE
    // ==========================================

    private void mockDashboardData(
            List<BudgetSummaryDto> budgetSummaries
    ) {

        mockCurrentUser();

        Expense food = createExpense(
                101L,
                user,
                "Food Expense",
                "2000.00",
                "Food"
        );

        Expense travel = createExpense(
                102L,
                user,
                "Travel Expense",
                "1500.00",
                "Travel"
        );

        when(expenseService.getAllExpenses(user))
                .thenReturn(List.of(food, travel));

        when(expenseService.getTotalExpenses(user))
                .thenReturn(new BigDecimal("3500.00"));

        when(expenseService.getExpenseCount(user))
                .thenReturn(2L);

        when(expenseService.getCategoryWiseExpenses(user))
                .thenReturn(Map.of(
                        "Food", new BigDecimal("2000.00"),
                        "Travel", new BigDecimal("1500.00")
                ));

        when(incomeService.getTotalIncome(user))
                .thenReturn(new BigDecimal("50000.00"));

        when(incomeService.getNetSavings(user))
                .thenReturn(new BigDecimal("46500.00"));

        when(incomeService.getSavingsRate(user))
                .thenReturn(new BigDecimal("93.00"));

        when(incomeService.getIncomeCount(user))
                .thenReturn(1L);

        when(budgetService.getBudgetSummaries(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(budgetSummaries);

        when(budgetService.getMonthlySpending(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(new BigDecimal("3500.00"));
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
    // HELPER: CREATE EXPENSE
    // ==========================================

    private Expense createExpense(
            Long id,
            User owner,
            String title,
            String amount,
            String category
    ) {

        Expense expense = new Expense();

        expense.setId(id);
        expense.setTitle(title);
        expense.setAmount(new BigDecimal(amount));
        expense.setCategory(category);
        expense.setDate(TEST_DATE);
        expense.setPaymentMethod("UPI");
        expense.setUser(owner);

        return expense;
    }

    // ==========================================
    // HELPER: CREATE BUDGET SUMMARY
    // ==========================================

    private BudgetSummaryDto createBudgetSummary(
            Long id,
            String category,
            String budgetAmount,
            String spentAmount,
            String status,
            YearMonth period
    ) {

        BigDecimal budget = new BigDecimal(budgetAmount);

        BigDecimal spent = new BigDecimal(spentAmount);

        BigDecimal remaining = budget.subtract(spent);

        BigDecimal utilization = spent
                .multiply(new BigDecimal("100"))
                .divide(
                        budget,
                        2,
                        RoundingMode.HALF_UP
                );

        BigDecimal progress = utilization
                .max(BigDecimal.ZERO)
                .min(new BigDecimal("100"));

        return new BudgetSummaryDto(
                id,
                category,
                budget,
                spent,
                remaining,
                utilization,
                progress,
                status,
                period.getMonthValue(),
                period.getYear()
        );
    }

    // ==========================================
    // HELPER: BUILD EXPENSE REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder expenseRequest(
            String title,
            String amount,
            String category,
            String date,
            String paymentMethod
    ) {

        return post("/expenses/save")
                .principal(principal)
                .contentType(
                        "application/x-www-form-urlencoded"
                )
                .param("title", title)
                .param("amount", amount)
                .param("category", category)
                .param("date", date)
                .param("paymentMethod", paymentMethod);
    }

    // ==========================================
    // HELPER: VALID EXPENSE REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder validExpenseRequest() {

        return expenseRequest(
                "Grocery Shopping",
                "1500.75",
                "Food",
                TEST_DATE.toString(),
                "UPI"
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
}
