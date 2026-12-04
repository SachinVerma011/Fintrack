
package com.expensetracker.controller.api;

import com.expensetracker.dto.BudgetDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.Budget;
import com.expensetracker.entity.User;
import com.expensetracker.exception.GlobalApiExceptionHandler;
import com.expensetracker.service.BudgetService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Budget REST API Tests")
class BudgetRestControllerTest {

    @Mock
    private BudgetService budgetService;

    @Mock
    private UserService userService;

    @InjectMocks
    private BudgetRestController budgetRestController;

    private MockMvc mockMvc;

    private User user;

    private User anotherUser;

    private Principal principal;

    private BudgetSummaryDto foodBudget;

    private BudgetSummaryDto overallBudget;

    private BudgetSummaryDto travelBudget;

    private BudgetSummaryDto shoppingBudget;

    private BudgetSummaryDto billsBudget;

    private static final String BASE_URL =
            "/api/v1/budgets";

    private static final String TEST_EMAIL =
            "budget-api@fintrack.example";

    private static final int TEST_MONTH = 1;

    private static final int TEST_YEAR = 2098;

    private static final String VALID_JSON = """
            {
                "category": "Food",
                "amount": 5000.00,
                "month": 1,
                "year": 2098
            }
            """;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        user = createUser(
                1L,
                "FinTrack Budget API User",
                TEST_EMAIL
        );

        anotherUser = createUser(
                2L,
                "Another Budget User",
                "another-budget@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        foodBudget = createSummary(
                101L,
                "Food",
                "5000.00",
                "3000.00",
                "SAFE"
        );

        overallBudget = createSummary(
                102L,
                "Overall",
                "30000.00",
                "25000.00",
                "WARNING"
        );

        travelBudget = createSummary(
                103L,
                "Travel",
                "4000.00",
                "3500.00",
                "WARNING"
        );

        shoppingBudget = createSummary(
                104L,
                "Shopping",
                "2000.00",
                "2000.00",
                "LIMIT_REACHED"
        );

        billsBudget = createSummary(
                105L,
                "Bills",
                "3000.00",
                "3500.00",
                "EXCEEDED"
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(budgetRestController)
                .setControllerAdvice(
                        new GlobalApiExceptionHandler()
                )
                .build();
    }

    // ==========================================
    // TC-01: GET MONTHLY BUDGETS
    // ==========================================

    @Test
    @DisplayName("TC-01: Get all monthly budgets")
    void shouldGetMonthlyBudgets()
            throws Exception {

        mockMonthlyBudgets(
                List.of(foodBudget, overallBudget)
        );

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$").isArray())

                .andExpect(jsonPath("$.length()")
                        .value(2))

                .andExpect(jsonPath("$[0].category")
                        .value("Food"))

                .andExpect(jsonPath("$[1].category")
                        .value("Overall"));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(
                userService,
                budgetService
        );
    }

    // ==========================================
    // TC-02: JSON RESPONSE STRUCTURE
    // ==========================================

    @Test
    @DisplayName("TC-02: Verify budget JSON structure")
    void shouldReturnCorrectBudgetJson()
            throws Exception {

        mockMonthlyBudgets(
                List.of(foodBudget)
        );

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$[0].id")
                        .value(101))

                .andExpect(jsonPath("$[0].category")
                        .value("Food"))

                .andExpect(jsonPath("$[0].budgetAmount")
                        .value(5000.00))

                .andExpect(jsonPath("$[0].spentAmount")
                        .value(3000.00))

                .andExpect(jsonPath("$[0].remainingAmount")
                        .value(2000.00))

                .andExpect(jsonPath("$[0].utilization")
                        .value(60.00))

                .andExpect(jsonPath("$[0].progressPercentage")
                        .value(60.00))

                .andExpect(jsonPath("$[0].status")
                        .value("SAFE"))

                .andExpect(jsonPath("$[0].month")
                        .value(TEST_MONTH))

                .andExpect(jsonPath("$[0].year")
                        .value(TEST_YEAR))

                .andExpect(jsonPath("$[0].user")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$[0].userId")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$[0].password")
                        .doesNotHaveJsonPath());
    }

    // ==========================================
    // TC-03: EMPTY BUDGET LIST
    // ==========================================

    @Test
    @DisplayName("TC-03: Return empty budget list")
    void shouldReturnEmptyBudgetList()
            throws Exception {

        mockMonthlyBudgets(List.of());

        mockMvc.perform(periodRequest(BASE_URL))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$").isArray())

                .andExpect(jsonPath("$.length()")
                        .value(0));

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-04: DEFAULT REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-04: Default to current month and year")
    void shouldUseDefaultReportingPeriod()
            throws Exception {

        mockCurrentUser();

        when(budgetService.getBudgetSummaries(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(List.of());

        YearMonth before = YearMonth.now();

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.length()")
                        .value(0));

        YearMonth after = YearMonth.now();

        ArgumentCaptor<Integer> monthCaptor =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> yearCaptor =
                ArgumentCaptor.forClass(Integer.class);

        verify(budgetService)
                .getBudgetSummaries(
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
    }

    // ==========================================
    // TC-05: CUSTOM REPORTING PERIOD
    // ==========================================

    @Test
    @DisplayName("TC-05: Support custom and boundary periods")
    void shouldSupportCustomReportingPeriod()
            throws Exception {

        mockCurrentUser();

        when(budgetService.getBudgetSummaries(
                eq(user),
                anyInt(),
                anyInt()
        )).thenReturn(List.of());

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "6")
                                .param("year", "2097")
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "1")
                                .param("year", "2000")
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "12")
                                .param("year", "2100")
                )
                .andExpect(status().isOk());

        YearMonth before = YearMonth.now();

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("month", "3")
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get(BASE_URL)
                                .principal(principal)
                                .param("year", "2096")
                )
                .andExpect(status().isOk());

        YearMonth after = YearMonth.now();

        ArgumentCaptor<Integer> months =
                ArgumentCaptor.forClass(Integer.class);

        ArgumentCaptor<Integer> years =
                ArgumentCaptor.forClass(Integer.class);

        verify(budgetService, times(5))
                .getBudgetSummaries(
                        eq(user),
                        months.capture(),
                        years.capture()
                );

        assertEquals(
                List.of(6, 1, 12, 3),
                months.getAllValues().subList(0, 4)
        );

        assertEquals(
                List.of(2097, 2000, 2100),
                years.getAllValues().subList(0, 3)
        );

        int defaultYear = years.getAllValues().get(3);

        assertTrue(
                defaultYear == before.getYear()
                        || defaultYear == after.getYear()
        );

        int defaultMonth = months.getAllValues().get(4);

        assertTrue(
                defaultMonth == before.getMonthValue()
                        || defaultMonth == after.getMonthValue()
        );

        assertEquals(
                2096,
                years.getAllValues().get(4)
        );
    }

    // ==========================================
    // TC-06: INVALID QUERY MONTH
    // ==========================================

    @Test
    @DisplayName("TC-06: Reject invalid reporting month")
    void shouldRejectInvalidReportingMonth()
            throws Exception {

        mockCurrentUser();

        for (String path : periodEndpoints()) {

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
                        .value("Month must be between 1 and 12"));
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
            );
        }

        verify(userService, times(9))
                .findByEmail(TEST_EMAIL);

        verifyNoInteractions(budgetService);
    }

    // ==========================================
    // TC-07: INVALID QUERY YEAR
    // ==========================================

    @Test
    @DisplayName("TC-07: Reject invalid reporting year")
    void shouldRejectInvalidReportingYear()
            throws Exception {

        mockCurrentUser();

        for (String path : periodEndpoints()) {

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
                        .value("Year must be between 2000 and 2100"));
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
            );
        }

        verify(userService, times(9))
                .findByEmail(TEST_EMAIL);

        verifyNoInteractions(budgetService);
    }

    // ==========================================
    // TC-08: GET BUDGET BY ID
    // ==========================================

    @Test
    @DisplayName("TC-08: Get individual budget by ID")
    void shouldGetBudgetById()
            throws Exception {

        mockMonthlyBudgets(
                List.of(overallBudget, foodBudget)
        );

        when(budgetService.getBudgetDto(
                101L,
                user
        )).thenReturn(toDto(foodBudget));

        mockMvc.perform(singleRequest(101L))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101))

                .andExpect(jsonPath("$.category")
                        .value("Food"))

                .andExpect(jsonPath("$.budgetAmount")
                        .value(5000.00))

                .andExpect(jsonPath("$.spentAmount")
                        .value(3000.00))

                .andExpect(jsonPath("$.status")
                        .value("SAFE"));

        InOrder order = inOrder(
                userService,
                budgetService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(budgetService)
                .getBudgetDto(101L, user);

        order.verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verifyNoMoreInteractions(
                userService,
                budgetService
        );
    }

    // ==========================================
    // TC-09: BUDGET NOT FOUND
    // ==========================================

    @Test
    @DisplayName("TC-09: Return 404 for missing budget")
    void shouldReturnNotFoundForMissingBudget()
            throws Exception {

        mockCurrentUser();

        when(budgetService.getBudgetDto(
                999L,
                user
        )).thenThrow(budgetNotFound());

        expectApiError(
                mockMvc.perform(singleRequest(999L)),
                404,
                BASE_URL + "/999"
        ).andExpect(jsonPath("$.message")
                .value("Budget not found"));

        verify(budgetService)
                .getBudgetDto(999L, user);

        verify(budgetService, never())
                .getBudgetSummaries(
                        any(User.class),
                        anyInt(),
                        anyInt()
                );

        // Budget DTO exists, but summary is missing.

        when(budgetService.getBudgetDto(
                101L,
                user
        )).thenReturn(toDto(foodBudget));

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(List.of(overallBudget));

        expectApiError(
                mockMvc.perform(singleRequest(101L)),
                404,
                BASE_URL + "/101"
        ).andExpect(jsonPath("$.message")
                .value("Budget not found"));
    }

    // ==========================================
    // TC-10: INVALID BUDGET ID
    // ==========================================

    @Test
    @DisplayName("TC-10: Reject invalid budget IDs")
    void shouldRejectInvalidBudgetId()
            throws Exception {

        for (String id :
                List.of(
                        "abc",
                        "1.5",
                        "9223372036854775808"
                )) {

            String path = BASE_URL + "/" + id;

            expectApiError(
                    mockMvc.perform(
                            get(path)
                                    .principal(principal)
                    ),
                    400,
                    path
            ).andExpect(jsonPath("$.message")
                    .value("Invalid value for parameter: id"));
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-11: CREATE VALID BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-11: Create valid category budget")
    void shouldCreateValidBudget()
            throws Exception {

        mockMonthlyBudgets(
                List.of(overallBudget, foodBudget)
        );

        mockMvc.perform(createRequest(VALID_JSON))

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.id")
                        .value(101))

                .andExpect(jsonPath("$.category")
                        .value("Food"))

                .andExpect(jsonPath("$.budgetAmount")
                        .value(5000.00))

                .andExpect(jsonPath("$.status")
                        .value("SAFE"));

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(BudgetDto.class);

        InOrder order = inOrder(
                userService,
                budgetService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(budgetService)
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        order.verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        BudgetDto submitted = captor.getValue();

        assertNull(submitted.getId());

        assertEquals(
                "Food",
                submitted.getCategory()
        );

        assertMoney(
                "5000.00",
                submitted.getAmount()
        );

        assertEquals(
                TEST_MONTH,
                submitted.getMonth()
        );

        assertEquals(
                TEST_YEAR,
                submitted.getYear()
        );

        verifyNoMoreInteractions(
                userService,
                budgetService
        );
    }

    // ==========================================
    // TC-12: LOCATION HEADER
    // ==========================================

    @Test
    @DisplayName("TC-12: Verify created budget Location header")
    void shouldReturnCorrectLocationHeader()
            throws Exception {

        mockMonthlyBudgets(
                List.of(foodBudget)
        );

        mockMvc.perform(createRequest(VALID_JSON))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        "Location",
                        BASE_URL + "/101"
                ))

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$.id")
                        .value(101));
    }

    // ==========================================
    // TC-13: CREATE OVERALL BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-13: Create overall monthly budget")
    void shouldCreateOverallBudget()
            throws Exception {

        mockMonthlyBudgets(
                List.of(foodBudget, overallBudget)
        );

        String request = VALID_JSON

                .replace("Food", "Overall")

                .replace("5000.00", "30000.00");

        mockMvc.perform(createRequest(request))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        "Location",
                        BASE_URL + "/102"
                ))

                .andExpect(jsonPath("$.id")
                        .value(102))

                .andExpect(jsonPath("$.category")
                        .value("Overall"))

                .andExpect(jsonPath("$.budgetAmount")
                        .value(30000.00))

                .andExpect(jsonPath("$.status")
                        .value("WARNING"));

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(BudgetDto.class);

        verify(budgetService)
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        assertNull(
                captor.getValue().getId()
        );

        assertEquals(
                "Overall",
                captor.getValue().getCategory()
        );

        assertMoney(
                "30000.00",
                captor.getValue().getAmount()
        );
    }

    // ==========================================
    // TC-14: CATEGORY VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-14: Validate budget category allowlist")
    void shouldValidateBudgetCategories()
            throws Exception {

        for (String category :
                List.of(
                        "",
                        "   ",
                        "InvalidCategory",
                        "food",
                        "Salary",
                        "FOOD"
                )) {

            String request = VALID_JSON.replace(
                    "\"Food\"",
                    "\"" + category + "\""
            );

            expectValidationError(
                    mockMvc.perform(
                            createRequest(request)
                    ),
                    "category",
                    BASE_URL
            );
        }

        verifyNoServiceInteractions();

        mockCurrentUser();

        List<String> validCategories = List.of(
                "Overall",
                "Food",
                "Travel",
                "Shopping",
                "Education",
                "Health",
                "Bills",
                "Entertainment",
                "Other"
        );

        List<BudgetSummaryDto> summaries =
                validCategories.stream()
                        .map(category ->
                                createSummary(
                                        200L + validCategories.indexOf(
                                                category
                                        ),
                                        category,
                                        "5000.00",
                                        "1000.00",
                                        "SAFE"
                                )
                        )
                        .toList();

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(summaries);

        for (String category : validCategories) {

            String request = VALID_JSON.replace(
                    "\"Food\"",
                    "\"" + category + "\""
            );

            mockMvc.perform(createRequest(request))

                    .andExpect(status().isCreated())

                    .andExpect(jsonPath("$.category")
                            .value(category));
        }

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(BudgetDto.class);

        verify(budgetService, times(9))
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        assertEquals(
                validCategories,
                captor.getAllValues()
                        .stream()
                        .map(BudgetDto::getCategory)
                        .toList()
        );
    }

    // ==========================================
    // TC-15: INVALID BUDGET AMOUNT
    // ==========================================

    @Test
    @DisplayName("TC-15: Reject invalid budget amounts")
    void shouldRejectInvalidBudgetAmount()
            throws Exception {

        for (String amount :
                List.of(
                        "0",
                        "-100",
                        "0.001",
                        "5000.123",
                        "1000000000000.00",
                        "null"
                )) {

            String request = VALID_JSON.replace(
                    "5000.00",
                    amount
            );

            expectValidationError(
                    mockMvc.perform(
                            createRequest(request)
                    ),
                    "amount",
                    BASE_URL
            );
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-16: REQUIRED FIELDS
    // ==========================================

    @Test
    @DisplayName("TC-16: Reject missing required fields")
    void shouldRejectMissingRequiredFields()
            throws Exception {

        expectApiError(
                mockMvc.perform(createRequest("{}")),
                400,
                BASE_URL
        )

                .andExpect(jsonPath("$.error")
                        .value("Validation Failed"))

                .andExpect(jsonPath("$.validationErrors.category")
                        .exists())

                .andExpect(jsonPath("$.validationErrors.amount")
                        .exists())

                .andExpect(jsonPath("$.validationErrors.month")
                        .exists())

                .andExpect(jsonPath("$.validationErrors.year")
                        .exists());

        String missingCategory = VALID_JSON.replace(
                "\"category\": \"Food\",",
                ""
        );

        expectValidationError(
                mockMvc.perform(
                        createRequest(missingCategory)
                ),
                "category",
                BASE_URL
        );

        String missingAmount = VALID_JSON.replace(
                "\"amount\": 5000.00,",
                ""
        );

        expectValidationError(
                mockMvc.perform(
                        createRequest(missingAmount)
                ),
                "amount",
                BASE_URL
        );

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-17: REQUEST MONTH VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-17: Reject invalid budget request month")
    void shouldRejectInvalidBudgetMonth()
            throws Exception {

        for (String month :
                List.of("0", "-1", "13", "null")) {

            String request = VALID_JSON.replace(
                    "\"month\": 1",
                    "\"month\": " + month
            );

            expectValidationError(
                    mockMvc.perform(
                            createRequest(request)
                    ),
                    "month",
                    BASE_URL
            );
        }

        String missingMonth = VALID_JSON.replace(
                "\"month\": 1,",
                ""
        );

        expectValidationError(
                mockMvc.perform(
                        createRequest(missingMonth)
                ),
                "month",
                BASE_URL
        );

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-18: REQUEST YEAR VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-18: Reject invalid budget request year")
    void shouldRejectInvalidBudgetYear()
            throws Exception {

        for (String year :
                List.of(
                        "1999",
                        "2101",
                        "-1",
                        "null"
                )) {

            String request = VALID_JSON.replace(
                    "\"year\": 2098",
                    "\"year\": " + year
            );

            expectValidationError(
                    mockMvc.perform(
                            createRequest(request)
                    ),
                    "year",
                    BASE_URL
            );
        }

        String missingYear = VALID_JSON.replace(
                ",\n    \"year\": 2098",
                ""
        );

        expectValidationError(
                mockMvc.perform(
                        createRequest(missingYear)
                ),
                "year",
                BASE_URL
        );

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-19: DUPLICATE BUDGET HANDLING
    // ==========================================

    @Test
    @DisplayName("TC-19: Handle duplicate budget errors")
    void shouldHandleDuplicateBudgetErrors()
            throws Exception {

        mockCurrentUser();

        when(budgetService.saveBudget(
                any(BudgetDto.class),
                eq(user)
        ))

                .thenThrow(
                        new IllegalArgumentException(
                                "Budget already exists for this category and month."
                        )
                )

                .thenThrow(
                        new DataIntegrityViolationException(
                                "Test database constraint violation"
                        )
                );

        expectApiError(
                mockMvc.perform(createRequest(VALID_JSON)),
                400,
                BASE_URL
        );

        expectApiError(
                mockMvc.perform(createRequest(VALID_JSON)),
                409,
                BASE_URL
        );

        verify(budgetService, times(2))
                .saveBudget(
                        any(BudgetDto.class),
                        eq(user)
                );

        verify(budgetService, never())
                .getBudgetSummaries(
                        any(User.class),
                        anyInt(),
                        anyInt()
                );
    }

    // ==========================================
    // TC-20: MALFORMED JSON
    // ==========================================

    @Test
    @DisplayName("TC-20: Reject malformed JSON requests")
    void shouldRejectMalformedJson()
            throws Exception {

        for (String request :
                List.of(
                        "",
                        "{\"category\":",
                        "{\"amount\": not-a-number}",
                        "[1, 2, 3]"
                )) {

            expectApiError(
                    mockMvc.perform(
                            createRequest(request)
                    ),
                    400,
                    BASE_URL
            ).andExpect(jsonPath("$.message")
                    .value(
                            "Invalid or missing JSON request body."
                    ));
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-21: UPDATE EXISTING BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-21: Update existing budget")
    void shouldUpdateExistingBudget()
            throws Exception {

        mockCurrentUser();

        Budget existing = createEntity(foodBudget);

        BudgetSummaryDto updatedSummary =
                createSummary(
                        101L,
                        "Food",
                        "8000.00",
                        "3000.00",
                        "SAFE"
                );

        when(budgetService.getBudgetById(
                101L,
                user
        )).thenReturn(existing);

        when(budgetService.getBudgetDto(
                101L,
                user
        )).thenReturn(toDto(updatedSummary));

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(List.of(updatedSummary));

        String request = VALID_JSON.replace(
                "5000.00",
                "8000.00"
        );

        mockMvc.perform(
                        updateRequest(101L, request)
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101))

                .andExpect(jsonPath("$.budgetAmount")
                        .value(8000.00))

                .andExpect(jsonPath("$.remainingAmount")
                        .value(5000.00))

                .andExpect(jsonPath("$.utilization")
                        .value(37.50));

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(BudgetDto.class);

        InOrder order = inOrder(
                userService,
                budgetService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(budgetService)
                .getBudgetById(101L, user);

        order.verify(budgetService)
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        order.verify(budgetService)
                .getBudgetDto(101L, user);

        order.verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        BudgetDto submitted = captor.getValue();

        assertEquals(
                Long.valueOf(101L),
                submitted.getId()
        );

        assertEquals(
                "Food",
                submitted.getCategory()
        );

        assertMoney(
                "8000.00",
                submitted.getAmount()
        );

        assertEquals(
                TEST_MONTH,
                submitted.getMonth()
        );

        assertEquals(
                TEST_YEAR,
                submitted.getYear()
        );

        verifyNoMoreInteractions(
                userService,
                budgetService
        );
    }

    // ==========================================
    // TC-22: UPDATE MISSING BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-22: Reject update of nonexistent budget")
    void shouldRejectUpdateOfMissingBudget()
            throws Exception {

        mockCurrentUser();

        when(budgetService.getBudgetById(
                999L,
                user
        )).thenThrow(budgetNotFound());

        expectApiError(
                mockMvc.perform(
                        updateRequest(
                                999L,
                                VALID_JSON
                        )
                ),
                404,
                BASE_URL + "/999"
        ).andExpect(jsonPath("$.message")
                .value("Budget not found"));

        verify(budgetService)
                .getBudgetById(999L, user);

        verify(budgetService, never())
                .saveBudget(
                        any(BudgetDto.class),
                        any(User.class)
                );

        verify(budgetService, never())
                .getBudgetDto(
                        anyLong(),
                        any(User.class)
                );
    }

    // ==========================================
    // TC-23: INVALID UPDATE REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-23: Reject invalid budget update")
    void shouldRejectInvalidUpdateRequest()
            throws Exception {

        String path = BASE_URL + "/101";

        expectValidationError(
                mockMvc.perform(
                        updateRequest(
                                101L,
                                VALID_JSON.replace(
                                        "Food",
                                        "Invalid"
                                )
                        )
                ),
                "category",
                path
        );

        expectValidationError(
                mockMvc.perform(
                        updateRequest(
                                101L,
                                VALID_JSON.replace(
                                        "5000.00",
                                        "-100"
                                )
                        )
                ),
                "amount",
                path
        );

        expectValidationError(
                mockMvc.perform(
                        updateRequest(
                                101L,
                                VALID_JSON.replace(
                                        "\"month\": 1",
                                        "\"month\": 13"
                                )
                        )
                ),
                "month",
                path
        );

        expectValidationError(
                mockMvc.perform(
                        updateRequest(
                                101L,
                                VALID_JSON.replace(
                                        "2098",
                                        "1999"
                                )
                        )
                ),
                "year",
                path
        );

        expectApiError(
                mockMvc.perform(
                        updateRequest(
                                101L,
                                "{\"category\":"
                        )
                ),
                400,
                path
        );

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-24: DELETE EXISTING BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-24: Delete existing budget")
    void shouldDeleteExistingBudget()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(
                        delete(BASE_URL + "/101")
                                .principal(principal)
                )

                .andExpect(status().isNoContent())

                .andExpect(content().string(""));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(budgetService)
                .deleteBudget(101L, user);

        verifyNoMoreInteractions(
                userService,
                budgetService
        );
    }

    // ==========================================
    // TC-25: DELETE MISSING BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-25: Reject deletion of nonexistent budget")
    void shouldRejectDeleteOfMissingBudget()
            throws Exception {

        mockCurrentUser();

        doThrow(budgetNotFound())

                .when(budgetService)

                .deleteBudget(999L, user);

        expectApiError(
                mockMvc.perform(
                        delete(BASE_URL + "/999")
                                .principal(principal)
                ),
                404,
                BASE_URL + "/999"
        ).andExpect(jsonPath("$.message")
                .value("Budget not found"));

        verify(budgetService)
                .deleteBudget(999L, user);
    }

    // ==========================================
    // TC-26: MONTHLY BUDGET SUMMARY
    // ==========================================

    @Test
    @DisplayName("TC-26: Return monthly budget overview")
    void shouldReturnMonthlyBudgetSummary()
            throws Exception {

        mockMonthlyBudgets(allBudgets());

        when(budgetService.getMonthlySpending(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(
                new BigDecimal("25000.00")
        );

        mockMvc.perform(
                        periodRequest(BASE_URL + "/summary")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.month")
                        .value(TEST_MONTH))

                .andExpect(jsonPath("$.year")
                        .value(TEST_YEAR))

                .andExpect(jsonPath("$.monthlySpending")
                        .value(25000.00))

                .andExpect(jsonPath("$.overallBudget.id")
                        .value(102))

                .andExpect(jsonPath("$.overallBudget.category")
                        .value("Overall"))

                .andExpect(jsonPath("$.overallBudget.budgetAmount")
                        .value(30000.00))

                .andExpect(jsonPath("$.categoryBudgets.length()")
                        .value(4))

                .andExpect(jsonPath("$.categoryBudgets[0].category")
                        .value("Food"))

                .andExpect(jsonPath("$.categoryBudgets[1].category")
                        .value("Travel"))

                .andExpect(jsonPath("$.categoryBudgets[2].category")
                        .value("Shopping"))

                .andExpect(jsonPath("$.categoryBudgets[3].category")
                        .value("Bills"))

                .andExpect(jsonPath("$.totalBudgets")
                        .value(5));

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(budgetService)
                .getMonthlySpending(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-27: BUDGET STATUS COUNTS
    // ==========================================

    @Test
    @DisplayName("TC-27: Calculate budget status counts")
    void shouldReturnCorrectBudgetStatusCounts()
            throws Exception {

        mockCurrentUser();

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        ))

                .thenReturn(allBudgets())

                .thenReturn(List.of(foodBudget))

                .thenReturn(List.of());

        when(budgetService.getMonthlySpending(
                user,
                TEST_MONTH,
                TEST_YEAR
        ))

                .thenReturn(
                        new BigDecimal("25000.00")
                )

                .thenReturn(
                        new BigDecimal("3000.00")
                )

                .thenReturn(BigDecimal.ZERO);

        mockMvc.perform(
                        periodRequest(BASE_URL + "/summary")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.totalBudgets")
                        .value(5))

                .andExpect(jsonPath("$.safeCount")
                        .value(1))

                .andExpect(jsonPath("$.warningCount")
                        .value(2))

                .andExpect(jsonPath("$.limitReachedCount")
                        .value(1))

                .andExpect(jsonPath("$.exceededCount")
                        .value(1))

                .andExpect(jsonPath("$.alertCount")
                        .value(4));

        // Only a safe category budget exists.

        mockMvc.perform(
                        periodRequest(BASE_URL + "/summary")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.overallBudget")
                        .doesNotExist())

                .andExpect(jsonPath("$.totalBudgets")
                        .value(1))

                .andExpect(jsonPath("$.safeCount")
                        .value(1))

                .andExpect(jsonPath("$.alertCount")
                        .value(0));

        // No budgets exist.

        mockMvc.perform(
                        periodRequest(BASE_URL + "/summary")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.overallBudget")
                        .doesNotExist())

                .andExpect(jsonPath("$.categoryBudgets.length()")
                        .value(0))

                .andExpect(jsonPath("$.monthlySpending")
                        .value(0))

                .andExpect(jsonPath("$.totalBudgets")
                        .value(0))

                .andExpect(jsonPath("$.safeCount")
                        .value(0))

                .andExpect(jsonPath("$.warningCount")
                        .value(0))

                .andExpect(jsonPath("$.limitReachedCount")
                        .value(0))

                .andExpect(jsonPath("$.exceededCount")
                        .value(0))

                .andExpect(jsonPath("$.alertCount")
                        .value(0));

        verify(budgetService, times(3))
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(budgetService, times(3))
                .getMonthlySpending(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-28: BUDGET ALERTS FILTERING
    // ==========================================

    @Test
    @DisplayName("TC-28: Return only actionable budget alerts")
    void shouldFilterBudgetAlerts()
            throws Exception {

        mockMonthlyBudgets(allBudgets());

        mockMvc.perform(
                        periodRequest(BASE_URL + "/alerts")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$").isArray())

                .andExpect(jsonPath("$.length()")
                        .value(4))

                .andExpect(jsonPath("$[0].category")
                        .value("Overall"))

                .andExpect(jsonPath("$[0].status")
                        .value("WARNING"))

                .andExpect(jsonPath("$[1].category")
                        .value("Travel"))

                .andExpect(jsonPath("$[1].status")
                        .value("WARNING"))

                .andExpect(jsonPath("$[2].status")
                        .value("LIMIT_REACHED"))

                .andExpect(jsonPath("$[3].status")
                        .value("EXCEEDED"))

                .andExpect(jsonPath("$[3].remainingAmount")
                        .value(-500.00))

                .andExpect(jsonPath("$[3].progressPercentage")
                        .value(100.00))

                .andExpect(jsonPath(
                        "$[?(@.status == 'SAFE')]"
                ).isEmpty());

        verify(budgetService)
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(budgetService, never())
                .getMonthlySpending(
                        any(User.class),
                        anyInt(),
                        anyInt()
                );
    }

    // ==========================================
    // TC-29: EMPTY BUDGET ALERTS
    // ==========================================

    @Test
    @DisplayName("TC-29: Return empty alerts for safe or absent budgets")
    void shouldReturnEmptyBudgetAlerts()
            throws Exception {

        mockCurrentUser();

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        ))

                .thenReturn(List.of(foodBudget))

                .thenReturn(List.of());

        for (int i = 0; i < 2; i++) {

            mockMvc.perform(
                            periodRequest(
                                    BASE_URL + "/alerts"
                            )
                    )

                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$").isArray())

                    .andExpect(jsonPath("$.length()")
                            .value(0));
        }

        verify(budgetService, times(2))
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );
    }

    // ==========================================
    // TC-30: AUTHENTICATED USER PROTECTION
    // ==========================================

    @Test
    @DisplayName("TC-30: Protect authenticated budget ownership")
    void shouldProtectUserSpecificBudgets()
            throws Exception {

        mockMonthlyBudgets(allBudgets());

        when(budgetService.getBudgetDto(
                101L,
                user
        )).thenReturn(toDto(foodBudget));

        when(budgetService.getBudgetById(
                101L,
                user
        )).thenReturn(createEntity(foodBudget));

        when(budgetService.getMonthlySpending(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(
                new BigDecimal("25000.00")
        );

        // List budgets.

        mockMvc.perform(
                        maliciousRequest(
                                periodRequest(BASE_URL)
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.length()")
                        .value(5));

        // Get individual budget.

        mockMvc.perform(
                        maliciousRequest(
                                singleRequest(101L)
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101));

        // Create budget.

        mockMvc.perform(
                        maliciousRequest(
                                createRequest(VALID_JSON)
                        )
                )

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.id")
                        .value(101));

        // Update budget.

        mockMvc.perform(
                        maliciousRequest(
                                updateRequest(
                                        101L,
                                        VALID_JSON
                                )
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101));

        // Delete budget.

        mockMvc.perform(
                        maliciousRequest(
                                delete(BASE_URL + "/101")
                                        .principal(principal)
                        )
                )

                .andExpect(status().isNoContent());

        // Get monthly summary.

        mockMvc.perform(
                        maliciousRequest(
                                periodRequest(
                                        BASE_URL + "/summary"
                                )
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.totalBudgets")
                        .value(5));

        // Get monthly alerts.

        mockMvc.perform(
                        maliciousRequest(
                                periodRequest(
                                        BASE_URL + "/alerts"
                                )
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.length()")
                        .value(4));

        verify(userService, times(7))
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

        verify(budgetService, times(6))
                .getBudgetSummaries(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(budgetService, times(2))
                .getBudgetDto(101L, user);

        verify(budgetService)
                .getBudgetById(101L, user);

        ArgumentCaptor<BudgetDto> captor =
                ArgumentCaptor.forClass(BudgetDto.class);

        verify(budgetService, times(2))
                .saveBudget(
                        captor.capture(),
                        eq(user)
                );

        List<BudgetDto> submitted =
                captor.getAllValues();

        assertNull(
                submitted.get(0).getId()
        );

        assertEquals(
                Long.valueOf(101L),
                submitted.get(1).getId()
        );

        verify(budgetService)
                .deleteBudget(101L, user);

        verify(budgetService)
                .getMonthlySpending(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        verify(budgetService, never())
                .getBudgetSummaries(
                        eq(anotherUser),
                        anyInt(),
                        anyInt()
                );

        verify(budgetService, never())
                .getBudgetDto(
                        anyLong(),
                        eq(anotherUser)
                );

        verify(budgetService, never())
                .getBudgetById(
                        anyLong(),
                        eq(anotherUser)
                );

        verify(budgetService, never())
                .saveBudget(
                        any(BudgetDto.class),
                        eq(anotherUser)
                );

        verify(budgetService, never())
                .deleteBudget(
                        anyLong(),
                        eq(anotherUser)
                );

        verify(budgetService, never())
                .getMonthlySpending(
                        eq(anotherUser),
                        anyInt(),
                        anyInt()
                );

        verifyNoMoreInteractions(
                userService,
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
    // HELPER: MOCK MONTHLY BUDGETS
    // ==========================================

    private void mockMonthlyBudgets(
            List<BudgetSummaryDto> budgets
    ) {

        mockCurrentUser();

        when(budgetService.getBudgetSummaries(
                user,
                TEST_MONTH,
                TEST_YEAR
        )).thenReturn(budgets);
    }

    // ==========================================
    // HELPER: ALL BUDGET FIXTURES
    // ==========================================

    private List<BudgetSummaryDto> allBudgets() {

        return List.of(
                foodBudget,
                overallBudget,
                travelBudget,
                shoppingBudget,
                billsBudget
        );
    }

    // ==========================================
    // HELPER: PERIOD ENDPOINTS
    // ==========================================

    private List<String> periodEndpoints() {

        return List.of(
                BASE_URL,
                BASE_URL + "/summary",
                BASE_URL + "/alerts"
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
    // HELPER: CREATE BUDGET SUMMARY
    // ==========================================

    private BudgetSummaryDto createSummary(
            Long id,
            String category,
            String amount,
            String spentAmount,
            String status
    ) {

        BigDecimal budget =
                new BigDecimal(amount);

        BigDecimal spent =
                new BigDecimal(spentAmount);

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
    // HELPER: CONVERT SUMMARY TO DTO
    // ==========================================

    private BudgetDto toDto(
            BudgetSummaryDto summary
    ) {

        BudgetDto dto = new BudgetDto();

        dto.setId(summary.id());

        dto.setCategory(summary.category());

        dto.setAmount(summary.budgetAmount());

        dto.setMonth(summary.month());

        dto.setYear(summary.year());

        return dto;
    }

    // ==========================================
    // HELPER: CREATE BUDGET ENTITY
    // ==========================================

    private Budget createEntity(
            BudgetSummaryDto summary
    ) {

        Budget budget = new Budget();

        budget.setId(summary.id());

        budget.setCategory(summary.category());

        budget.setAmount(summary.budgetAmount());

        budget.setMonth(summary.month());

        budget.setYear(summary.year());

        budget.setUser(user);

        return budget;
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
    // HELPER: INDIVIDUAL BUDGET REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder singleRequest(
            Long id
    ) {

        return get(BASE_URL + "/" + id)

                .principal(principal)

                .accept(MediaType.APPLICATION_JSON);
    }

    // ==========================================
    // HELPER: CREATE REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder createRequest(
            String json
    ) {

        return post(BASE_URL)

                .principal(principal)

                .contentType(MediaType.APPLICATION_JSON)

                .accept(MediaType.APPLICATION_JSON)

                .content(json);
    }

    // ==========================================
    // HELPER: UPDATE REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder updateRequest(
            Long id,
            String json
    ) {

        return put(BASE_URL + "/" + id)

                .principal(principal)

                .contentType(MediaType.APPLICATION_JSON)

                .accept(MediaType.APPLICATION_JSON)

                .content(json);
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
    // HELPER: BUDGET NOT FOUND
    // ==========================================

    private ResponseStatusException budgetNotFound() {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Budget not found"
        );
    }

    // ==========================================
    // HELPER: ASSERT API ERROR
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

    // ==========================================
    // HELPER: ASSERT VALIDATION ERROR
    // ==========================================

    private ResultActions expectValidationError(
            ResultActions result,
            String field,
            String path
    ) throws Exception {

        return expectApiError(
                result,
                400,
                path
        )

                .andExpect(jsonPath("$.error")
                        .value("Validation Failed"))

                .andExpect(jsonPath("$.message")
                        .value(
                                "Please provide valid request data."
                        ))

                .andExpect(jsonPath(
                        "$.validationErrors." + field
                ).exists());
    }

    // ==========================================
    // HELPER: VERIFY NO SERVICE INTERACTIONS
    // ==========================================

    private void verifyNoServiceInteractions() {

        verifyNoInteractions(
                userService,
                budgetService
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
