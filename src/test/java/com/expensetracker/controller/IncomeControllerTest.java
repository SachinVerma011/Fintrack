
package com.expensetracker.controller;

import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;
import com.expensetracker.service.IncomeService;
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

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Income Controller Tests")
class IncomeControllerTest {

    @Mock
    private IncomeService incomeService;

    @Mock
    private UserService userService;

    @InjectMocks
    private IncomeController incomeController;

    private MockMvc mockMvc;

    private LocalValidatorFactoryBean validator;

    private User user;
    private User anotherUser;
    private Principal principal;

    private static final String TEST_EMAIL =
            "income-test@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Income User";

    private static final LocalDate TEST_DATE =
            LocalDate.of(2098, 1, 15);

    private static final String VALIDATION_ERROR =
            "Please enter valid income details.";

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
                "Another Income User",
                "another-income@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        validator = new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        InternalResourceViewResolver viewResolver =
                new InternalResourceViewResolver();

        viewResolver.setPrefix("/templates/");
        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(incomeController)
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
    // TC-01: INCOME DASHBOARD HTTP RESPONSE
    // ==========================================

    @Test
    @DisplayName("TC-01: Display income dashboard successfully")
    void shouldDisplayIncomeDashboard()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(
                        "userName",
                        "incomes",
                        "totalIncome",
                        "incomeCount",
                        "netSavings",
                        "savingsRate"
                ));

        verify(userService)
                .findByEmail(TEST_EMAIL);
    }

    // ==========================================
    // TC-02: CORRECT DASHBOARD VIEW
    // ==========================================

    @Test
    @DisplayName("TC-02: Return correct income view")
    void shouldReturnIncomeView()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("income"))
                .andExpect(forwardedUrl(
                        "/templates/income.html"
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

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "userName",
                        TEST_NAME
                ));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());
    }

    // ==========================================
    // TC-04: USER-SPECIFIC INCOME LIST
    // ==========================================

    @Test
    @DisplayName("TC-04: Display user-specific income records")
    void shouldDisplayUserIncomeRecords()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(result -> {

                    List<?> incomes = assertInstanceOf(
                            List.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("incomes")
                    );

                    assertEquals(2, incomes.size());

                    Income first = assertInstanceOf(
                            Income.class,
                            incomes.get(0)
                    );

                    Income second = assertInstanceOf(
                            Income.class,
                            incomes.get(1)
                    );

                    assertEquals(
                            "Monthly Salary",
                            first.getSource()
                    );

                    assertEquals(
                            "Freelance Project",
                            second.getSource()
                    );

                    assertEquals(
                            user.getId(),
                            first.getUser().getId()
                    );

                    assertEquals(
                            user.getId(),
                            second.getUser().getId()
                    );

                    assertMoney(
                            "50000.00",
                            first.getAmount()
                    );

                    assertMoney(
                            "10000.00",
                            second.getAmount()
                    );
                });

        verify(incomeService)
                .getAllIncomes(user);

        verify(incomeService, never())
                .getAllIncomes(anotherUser);
    }

    // ==========================================
    // TC-05: TOTAL INCOME
    // ==========================================

    @Test
    @DisplayName("TC-05: Display correct total income")
    void shouldDisplayTotalIncome()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "totalIncome",
                        new BigDecimal("60000.00")
                ));

        verify(incomeService)
                .getTotalIncome(user);
    }

    // ==========================================
    // TC-06: INCOME COUNT
    // ==========================================

    @Test
    @DisplayName("TC-06: Display correct income count")
    void shouldDisplayIncomeCount()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "incomeCount",
                        2L
                ));

        verify(incomeService)
                .getIncomeCount(user);
    }

    // ==========================================
    // TC-07: NET SAVINGS
    // ==========================================

    @Test
    @DisplayName("TC-07: Display correct net savings")
    void shouldDisplayNetSavings()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "netSavings",
                        new BigDecimal("45000.00")
                ));

        verify(incomeService)
                .getNetSavings(user);
    }

    // ==========================================
    // TC-08: SAVINGS RATE
    // ==========================================

    @Test
    @DisplayName("TC-08: Display correct savings rate")
    void shouldDisplaySavingsRate()
            throws Exception {

        mockDashboardData();

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "savingsRate",
                        new BigDecimal("75.00")
                ));

        verify(incomeService)
                .getSavingsRate(user);
    }

    // ==========================================
    // TC-09: EMPTY INCOME DASHBOARD
    // ==========================================

    @Test
    @DisplayName("TC-09: Display empty income dashboard")
    void shouldDisplayEmptyIncomeDashboard()
            throws Exception {

        mockDashboardData(
                List.of(),
                BigDecimal.ZERO,
                0L,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );

        mockMvc.perform(
                        get("/incomes")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("income"))
                .andExpect(model().attribute(
                        "userName",
                        TEST_NAME
                ))
                .andExpect(model().attribute(
                        "incomes",
                        List.of()
                ))
                .andExpect(model().attribute(
                        "totalIncome",
                        BigDecimal.ZERO
                ))
                .andExpect(model().attribute(
                        "incomeCount",
                        0L
                ))
                .andExpect(model().attribute(
                        "netSavings",
                        BigDecimal.ZERO
                ))
                .andExpect(model().attribute(
                        "savingsRate",
                        BigDecimal.ZERO
                ));

        verify(incomeService)
                .getAllIncomes(user);

        verify(incomeService)
                .getTotalIncome(user);

        verify(incomeService)
                .getIncomeCount(user);

        verify(incomeService)
                .getNetSavings(user);

        verify(incomeService)
                .getSavingsRate(user);
    }

    // ==========================================
    // TC-10: ADD INCOME FORM
    // ==========================================

    @Test
    @DisplayName("TC-10: Display add income form")
    void shouldDisplayAddIncomeForm()
            throws Exception {

        LocalDate beforeRequest = LocalDate.now();

        mockMvc.perform(
                        get("/incomes/add")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-income"))
                .andExpect(model().attributeExists(
                        "income"
                ))
                .andExpect(forwardedUrl(
                        "/templates/add-income.html"
                ))
                .andExpect(result -> {

                    Income income = assertInstanceOf(
                            Income.class,
                            result.getModelAndView()
                                    .getModel()
                                    .get("income")
                    );

                    assertNull(income.getId());

                    assertNull(income.getSource());

                    assertNull(income.getAmount());

                    assertNull(income.getCategory());

                    assertNull(income.getDescription());

                    assertNull(income.getUser());

                    assertTrue(
                            beforeRequest.equals(
                                    income.getDate()
                            )
                            ||
                            LocalDate.now().equals(
                                    income.getDate()
                            )
                    );
                });

        verifyNoInteractions(
                incomeService,
                userService
        );
    }

    // ==========================================
    // TC-11: VALID INCOME SUBMISSION
    // ==========================================

    @Test
    @DisplayName("TC-11: Save valid income successfully")
    void shouldSaveValidIncome()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(validIncomeRequest())
                .andExpect(status().isFound())
                .andExpect(view().name(
                        "redirect:/incomes"
                ))
                .andExpect(redirectedUrl(
                        "/incomes"
                ));

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        verify(incomeService)
                .saveIncome(
                        captor.capture(),
                        eq(user)
                );

        Income submitted = captor.getValue();

        assertAll(
                () -> assertNull(
                        submitted.getId()
                ),
                () -> assertEquals(
                        "Monthly Salary",
                        submitted.getSource()
                ),
                () -> assertMoney(
                        "50000.75",
                        submitted.getAmount()
                ),
                () -> assertEquals(
                        "Salary",
                        submitted.getCategory()
                ),
                () -> assertEquals(
                        TEST_DATE,
                        submitted.getDate()
                ),
                () -> assertEquals(
                        "Monthly salary payment",
                        submitted.getDescription()
                ),
                () -> assertNull(
                        submitted.getUser()
                )
        );

        verify(incomeService, never())
                .getIncomeById(
                        anyLong(),
                        any(User.class)
                );

        verify(userService)
                .findByEmail(TEST_EMAIL);
    }

    // ==========================================
    // TC-12: INVALID INCOME SOURCE
    // ==========================================

    @Test
    @DisplayName("TC-12: Reject invalid income source")
    void shouldRejectInvalidIncomeSource()
            throws Exception {

        mockCurrentUser();

        for (String invalidSource :
                List.of("", "   ")) {

            mockMvc.perform(
                            incomeRequest(
                                    invalidSource,
                                    "50000",
                                    "Salary",
                                    TEST_DATE.toString(),
                                    "Test description"
                            )
                    )
                    .andExpect(status().isOk())
                    .andExpect(view().name(
                            "add-income"
                    ))
                    .andExpect(
                            model().attributeHasFieldErrorCode(
                                    "income",
                                    "source",
                                    "NotBlank"
                            )
                    )
                    .andExpect(model().attribute(
                            "error",
                            VALIDATION_ERROR
                    ));
        }

        mockMvc.perform(
                        incomeRequest(
                                "A".repeat(151),
                                "50000",
                                "Salary",
                                TEST_DATE.toString(),
                                "Test description"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-income"))
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "income",
                                "source",
                                "Size"
                        )
                );

        verifyNoInteractions(incomeService);
    }

    // ==========================================
    // TC-13: INVALID INCOME AMOUNT
    // ==========================================

    @Test
    @DisplayName("TC-13: Reject invalid income amounts")
    void shouldRejectInvalidIncomeAmount()
            throws Exception {

        mockCurrentUser();

        for (String invalidAmount :
                List.of("0", "-500", "0.001")) {

            mockMvc.perform(
                            incomeRequest(
                                    "Monthly Salary",
                                    invalidAmount,
                                    "Salary",
                                    TEST_DATE.toString(),
                                    "Test description"
                            )
                    )
                    .andExpect(status().isOk())
                    .andExpect(view().name(
                            "add-income"
                    ))
                    .andExpect(
                            model().attributeHasFieldErrors(
                                    "income",
                                    "amount"
                            )
                    );
        }

        for (String invalidAmount :
                List.of(
                        "100.123",
                        "1000000000000"
                )) {

            mockMvc.perform(
                            incomeRequest(
                                    "Monthly Salary",
                                    invalidAmount,
                                    "Salary",
                                    TEST_DATE.toString(),
                                    "Test description"
                            )
                    )
                    .andExpect(status().isOk())
                    .andExpect(view().name(
                            "add-income"
                    ))
                    .andExpect(
                            model().attributeHasFieldErrorCode(
                                    "income",
                                    "amount",
                                    "Digits"
                            )
                    );
        }

        mockMvc.perform(
                        incomeRequest(
                                "Monthly Salary",
                                "invalid",
                                "Salary",
                                TEST_DATE.toString(),
                                "Test description"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-income"))
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "income",
                                "amount",
                                "typeMismatch"
                        )
                );

        verifyNoInteractions(incomeService);
    }

    // ==========================================
    // TC-14: MISSING REQUIRED FIELDS
    // ==========================================

    @Test
    @DisplayName("TC-14: Reject missing required income fields")
    void shouldRejectMissingRequiredFields()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(
                        post("/incomes/save")
                                .principal(principal)
                                .contentType(
                                        MediaType.APPLICATION_FORM_URLENCODED
                                )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-income"))
                .andExpect(
                        model().attributeHasFieldErrors(
                                "income",
                                "source",
                                "amount",
                                "category",
                                "date"
                        )
                )
                .andExpect(model().attribute(
                        "error",
                        VALIDATION_ERROR
                ));

        mockMvc.perform(
                        incomeRequest(
                                "Monthly Salary",
                                "50000",
                                "A".repeat(101),
                                TEST_DATE.toString(),
                                ""
                        )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-income"))
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "income",
                                "category",
                                "Size"
                        )
                );

        verifyNoInteractions(incomeService);
    }

    // ==========================================
    // TC-15: INVALID INCOME DATE
    // ==========================================

    @Test
    @DisplayName("TC-15: Reject invalid income dates")
    void shouldRejectInvalidIncomeDate()
            throws Exception {

        mockCurrentUser();

        for (String invalidDate :
                List.of(
                        "invalid-date",
                        "2098-13-15",
                        "2098-02-30"
                )) {

            mockMvc.perform(
                            incomeRequest(
                                    "Monthly Salary",
                                    "50000",
                                    "Salary",
                                    invalidDate,
                                    "Test description"
                            )
                    )
                    .andExpect(status().isOk())
                    .andExpect(view().name(
                            "add-income"
                    ))
                    .andExpect(
                            model().attributeHasFieldErrorCode(
                                    "income",
                                    "date",
                                    "typeMismatch"
                            )
                    )
                    .andExpect(model().attribute(
                            "error",
                            VALIDATION_ERROR
                    ));
        }

        verifyNoInteractions(incomeService);
    }

    // ==========================================
    // TC-16: DESCRIPTION VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-16: Validate optional description and length")
    void shouldValidateIncomeDescription()
            throws Exception {

        mockCurrentUser();

        // Description longer than 500 characters.

        mockMvc.perform(
                        incomeRequest(
                                "Monthly Salary",
                                "50000",
                                "Salary",
                                TEST_DATE.toString(),
                                "A".repeat(501)
                        )
                )
                .andExpect(status().isOk())
                .andExpect(view().name("add-income"))
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "income",
                                "description",
                                "Size"
                        )
                );

        verifyNoInteractions(incomeService);

        // Exactly 500 characters must be accepted.

        String maximumDescription = "A".repeat(500);

        mockMvc.perform(
                        incomeRequest(
                                "Monthly Salary",
                                "50000",
                                "Salary",
                                TEST_DATE.toString(),
                                maximumDescription
                        )
                )
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/incomes"));

        // Description is optional.

        mockMvc.perform(
                        post("/incomes/save")
                                .principal(principal)
                                .contentType(
                                        MediaType.APPLICATION_FORM_URLENCODED
                                )
                                .param(
                                        "source",
                                        "Freelance Project"
                                )
                                .param(
                                        "amount",
                                        "10000"
                                )
                                .param(
                                        "category",
                                        "Freelancing"
                                )
                                .param(
                                        "date",
                                        TEST_DATE.toString()
                                )
                )
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/incomes"));

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        verify(incomeService, times(2))
                .saveIncome(
                        captor.capture(),
                        eq(user)
                );

        List<Income> submitted =
                captor.getAllValues();

        assertEquals(
                maximumDescription,
                submitted.get(0).getDescription()
        );

        assertNull(
                submitted.get(1).getDescription()
        );
    }

    // ==========================================
    // TC-17: EDIT INCOME FORM
    // ==========================================

    @Test
    @DisplayName("TC-17: Display edit form for owned income")
    void shouldDisplayEditIncomeForm()
            throws Exception {

        mockCurrentUser();

        Income existing = createIncome(
                100L,
                user,
                "Existing Salary",
                "45000.00",
                "Salary",
                "Existing income description"
        );

        when(incomeService.getIncomeById(
                100L,
                user
        )).thenReturn(existing);

        mockMvc.perform(
                        get("/incomes/edit/100")
                                .principal(principal)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("edit-income"))
                .andExpect(model().attribute(
                        "income",
                        existing
                ))
                .andExpect(forwardedUrl(
                        "/templates/edit-income.html"
                ));

        verify(incomeService)
                .getIncomeById(100L, user);

        verifyNoMoreInteractions(incomeService);
    }

    // ==========================================
    // TC-18: UPDATE EXISTING INCOME
    // ==========================================

    @Test
    @DisplayName("TC-18: Update owned income and reject invalid edit")
    void shouldUpdateExistingIncome()
            throws Exception {

        mockCurrentUser();

        Income existing = createIncome(
                100L,
                user,
                "Original Salary",
                "45000",
                "Salary",
                "Original description"
        );

        when(incomeService.getIncomeById(
                100L,
                user
        )).thenReturn(existing);

        mockMvc.perform(
                        incomeRequest(
                                "Updated Salary",
                                "55000.75",
                                "Salary",
                                TEST_DATE.toString(),
                                "Updated salary payment"
                        ).param("id", "100")
                )
                .andExpect(status().isFound())
                .andExpect(view().name(
                        "redirect:/incomes"
                ))
                .andExpect(redirectedUrl(
                        "/incomes"
                ));

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        InOrder order = inOrder(incomeService);

        // Ownership must be checked before saving.

        order.verify(incomeService)
                .getIncomeById(100L, user);

        order.verify(incomeService)
                .saveIncome(
                        captor.capture(),
                        eq(user)
                );

        Income submitted = captor.getValue();

        assertAll(
                () -> assertEquals(
                        100L,
                        submitted.getId()
                ),
                () -> assertEquals(
                        "Updated Salary",
                        submitted.getSource()
                ),
                () -> assertMoney(
                        "55000.75",
                        submitted.getAmount()
                ),
                () -> assertEquals(
                        "Salary",
                        submitted.getCategory()
                ),
                () -> assertEquals(
                        TEST_DATE,
                        submitted.getDate()
                ),
                () -> assertEquals(
                        "Updated salary payment",
                        submitted.getDescription()
                )
        );

        // Invalid edit must return edit-income view.

        mockMvc.perform(
                        incomeRequest(
                                "",
                                "55000.75",
                                "Salary",
                                TEST_DATE.toString(),
                                "Updated salary payment"
                        ).param("id", "100")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("edit-income"))
                .andExpect(
                        model().attributeHasFieldErrors(
                                "income",
                                "source"
                        )
                )
                .andExpect(model().attribute(
                        "error",
                        VALIDATION_ERROR
                ));

        verify(incomeService, times(2))
                .getIncomeById(100L, user);

        verify(incomeService, times(1))
                .saveIncome(
                        any(Income.class),
                        eq(user)
                );
    }

    // ==========================================
    // TC-19: DELETE INCOME
    // ==========================================

    @Test
    @DisplayName("TC-19: Delete owned income successfully")
    void shouldDeleteIncomeSuccessfully()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(
                        post("/incomes/delete/100")
                                .principal(principal)
                )
                .andExpect(status().isFound())
                .andExpect(view().name(
                        "redirect:/incomes"
                ))
                .andExpect(redirectedUrl(
                        "/incomes"
                ));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(incomeService)
                .deleteIncome(100L, user);

        verify(incomeService, never())
                .deleteIncome(100L, anotherUser);

        verifyNoMoreInteractions(incomeService);
    }

    // ==========================================
    // TC-20: OWNERSHIP AND MASS ASSIGNMENT
    // ==========================================

    @Test
    @DisplayName("TC-20: Reject unauthorized access and ownership manipulation")
    void shouldProtectIncomeOwnership()
            throws Exception {

        mockCurrentUser();

        Long unauthorizedId = 999L;

        when(incomeService.getIncomeById(
                unauthorizedId,
                user
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Income not found"
                )
        );

        doThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Income not found"
                )
        ).when(incomeService)
                .deleteIncome(
                        unauthorizedId,
                        user
                );

        // Unauthorized edit request.

        mockMvc.perform(
                        get("/incomes/edit/999")
                                .principal(principal)
                )
                .andExpect(status().isNotFound());

        // Unauthorized update request.

        mockMvc.perform(
                        validIncomeRequest()
                                .param("id", "999")
                )
                .andExpect(status().isNotFound());

        // Unauthorized update with invalid form data.

        mockMvc.perform(
                        incomeRequest(
                                "",
                                "50000",
                                "Salary",
                                TEST_DATE.toString(),
                                "Test description"
                        ).param("id", "999")
                )
                .andExpect(status().isNotFound());

        // Unauthorized delete request.

        mockMvc.perform(
                        post("/incomes/delete/999")
                                .principal(principal)
                )
                .andExpect(status().isNotFound());

        verify(incomeService, times(3))
                .getIncomeById(
                        unauthorizedId,
                        user
                );

        verify(incomeService)
                .deleteIncome(
                        unauthorizedId,
                        user
                );

        verify(incomeService, never())
                .saveIncome(
                        any(Income.class),
                        any(User.class)
                );

        // Attempt to manipulate income ownership.

        mockMvc.perform(
                        validIncomeRequest()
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
                        "/incomes"
                ));

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        verify(incomeService)
                .saveIncome(
                        captor.capture(),
                        eq(user)
                );

        Income submitted = captor.getValue();

        assertNull(
                submitted.getUser(),
                "Client must not assign income ownership"
        );

        assertNull(submitted.getId());

        assertEquals(
                "Monthly Salary",
                submitted.getSource()
        );

        assertMoney(
                "50000.75",
                submitted.getAmount()
        );

        verify(userService, times(5))
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

        verify(incomeService, never())
                .saveIncome(
                        any(Income.class),
                        eq(anotherUser)
                );

        verifyNoMoreInteractions(incomeService);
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

        Income salary = createIncome(
                101L,
                user,
                "Monthly Salary",
                "50000.00",
                "Salary",
                "Monthly salary payment"
        );

        Income freelance = createIncome(
                102L,
                user,
                "Freelance Project",
                "10000.00",
                "Freelancing",
                "Software development project"
        );

        mockDashboardData(
                List.of(salary, freelance),
                new BigDecimal("60000.00"),
                2L,
                new BigDecimal("45000.00"),
                new BigDecimal("75.00")
        );
    }

    // ==========================================
    // HELPER: PARAMETERIZED DASHBOARD DATA
    // NO DUPLICATE STUBBING
    // ==========================================

    private void mockDashboardData(
            List<Income> incomes,
            BigDecimal totalIncome,
            long incomeCount,
            BigDecimal netSavings,
            BigDecimal savingsRate
    ) {

        mockCurrentUser();

        when(incomeService.getAllIncomes(user))
                .thenReturn(incomes);

        when(incomeService.getTotalIncome(user))
                .thenReturn(totalIncome);

        when(incomeService.getIncomeCount(user))
                .thenReturn(incomeCount);

        when(incomeService.getNetSavings(user))
                .thenReturn(netSavings);

        when(incomeService.getSavingsRate(user))
                .thenReturn(savingsRate);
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
    // HELPER: CREATE INCOME
    // ==========================================

    private Income createIncome(
            Long id,
            User owner,
            String source,
            String amount,
            String category,
            String description
    ) {

        Income income = new Income();

        income.setId(id);
        income.setSource(source);
        income.setAmount(new BigDecimal(amount));
        income.setCategory(category);
        income.setDate(TEST_DATE);
        income.setDescription(description);
        income.setUser(owner);

        return income;
    }

    // ==========================================
    // HELPER: BUILD INCOME REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder incomeRequest(
            String source,
            String amount,
            String category,
            String date,
            String description
    ) {

        return post("/incomes/save")
                .principal(principal)
                .contentType(
                        MediaType.APPLICATION_FORM_URLENCODED
                )
                .param("source", source)
                .param("amount", amount)
                .param("category", category)
                .param("date", date)
                .param("description", description);
    }

    // ==========================================
    // HELPER: VALID INCOME REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder validIncomeRequest() {

        return incomeRequest(
                "Monthly Salary",
                "50000.75",
                "Salary",
                TEST_DATE.toString(),
                "Monthly salary payment"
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
