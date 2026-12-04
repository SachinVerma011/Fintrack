
package com.expensetracker.controller.api;

import com.expensetracker.dto.ExpenseFilterDto;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.TransactionService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Expense REST API Tests")
class ExpenseRestControllerTest {

    @Mock
    private ExpenseService expenseService;

    @Mock
    private TransactionService transactionService;

    @Mock
    private UserService userService;

    @InjectMocks
    private ExpenseRestController expenseRestController;

    private MockMvc mockMvc;

    private User user;

    private User anotherUser;

    private Principal principal;

    private Expense expense;

    private static final String BASE_URL =
            "/api/v1/expenses";

    private static final String TEST_EMAIL =
            "expense-api@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack API User";

    private static final LocalDate TEST_DATE =
            LocalDate.of(2098, 1, 15);

    private static final String VALID_JSON = """
            {
                "title": "College Books",
                "amount": 1500.00,
                "category": "Education",
                "date": "2098-01-15",
                "paymentMethod": "UPI"
            }
            """;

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
                "Another API User",
                "another-api@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        expense = createExpense(
                101L,
                "College Books",
                "1500.00",
                "Education",
                TEST_DATE,
                "UPI",
                user
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(expenseRestController)
                .build();
    }

    // ==========================================
    // TC-01: GET ALL EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-01: Get all expenses")
    void shouldGetAllExpenses() throws Exception {

        mockDefaultPage();

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))

                .andExpect(jsonPath("$.content").isArray())

                .andExpect(jsonPath("$.content.length()")
                        .value(1))

                .andExpect(jsonPath("$.content[0].id")
                        .value(101))

                .andExpect(jsonPath("$.content[0].title")
                        .value("College Books"));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(transactionService)
                .searchExpenses(
                        eq(user),
                        any(ExpenseFilterDto.class)
                );

        verify(transactionService)
                .calculateFilteredTotal(
                        eq(user),
                        any(ExpenseFilterDto.class)
                );

        verifyNoInteractions(expenseService);
    }

    // ==========================================
    // TC-02: JSON RESPONSE STRUCTURE
    // ==========================================

    @Test
    @DisplayName("TC-02: Verify expense JSON response structure")
    void shouldReturnCorrectJsonStructure()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content[0].id")
                        .value(101))

                .andExpect(jsonPath("$.content[0].title")
                        .value("College Books"))

                .andExpect(jsonPath("$.content[0].amount")
                        .value(1500.00))

                .andExpect(jsonPath("$.content[0].category")
                        .value("Education"))

                .andExpect(jsonPath("$.content[0].date")
                        .exists())

                .andExpect(jsonPath("$.content[0].paymentMethod")
                        .value("UPI"))

                .andExpect(jsonPath("$.page").value(0))

                .andExpect(jsonPath("$.size").value(10))

                .andExpect(jsonPath("$.totalElements").value(1))

                .andExpect(jsonPath("$.totalPages").value(1))

                .andExpect(jsonPath("$.first").value(true))

                .andExpect(jsonPath("$.last").value(true))

                .andExpect(jsonPath("$.filteredTotal")
                        .value(1500.00))

                .andExpect(jsonPath("$.content[0].user")
                        .doesNotExist())

                .andExpect(jsonPath("$.content[0].password")
                        .doesNotExist())

                .andExpect(jsonPath("$.content[0].userId")
                        .doesNotExist());
    }

    // ==========================================
    // TC-03: EMPTY EXPENSE LIST
    // ==========================================

    @Test
    @DisplayName("TC-03: Handle empty expense list")
    void shouldReturnEmptyExpenseList()
            throws Exception {

        Page<Expense> emptyPage =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(0, 10),
                        0
                );

        mockPage(
                emptyPage,
                BigDecimal.ZERO
        );

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content").isEmpty())

                .andExpect(jsonPath("$.page").value(0))

                .andExpect(jsonPath("$.size").value(10))

                .andExpect(jsonPath("$.totalElements").value(0))

                .andExpect(jsonPath("$.totalPages").value(0))

                .andExpect(jsonPath("$.filteredTotal").value(0))

                .andExpect(jsonPath("$.first").value(true))

                .andExpect(jsonPath("$.last").value(true));
    }

    // ==========================================
    // TC-04: DEFAULT PAGINATION
    // ==========================================

    @Test
    @DisplayName("TC-04: Apply default pagination")
    void shouldApplyDefaultPagination()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.page").value(0))

                .andExpect(jsonPath("$.size").value(10));

        ExpenseFilterDto filter = captureFilter();

        assertEquals(0, filter.getPage());

        assertEquals(10, filter.getSize());

        assertEquals("date", filter.getSortBy());

        assertEquals("desc", filter.getSortDir());

        assertNull(filter.getKeyword());

        assertNull(filter.getCategory());
    }

    // ==========================================
    // TC-05: CUSTOM PAGINATION
    // ==========================================

    @Test
    @DisplayName("TC-05: Apply custom pagination")
    void shouldApplyCustomPagination()
            throws Exception {

        Page<Expense> page =
                new PageImpl<>(
                        List.of(expense),
                        PageRequest.of(2, 5),
                        11
                );

        mockPage(
                page,
                new BigDecimal("25000.00")
        );

        mockMvc.perform(
                        listRequest()
                                .param("page", "2")
                                .param("size", "5")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.page").value(2))

                .andExpect(jsonPath("$.size").value(5))

                .andExpect(jsonPath("$.totalElements").value(11))

                .andExpect(jsonPath("$.totalPages").value(3))

                .andExpect(jsonPath("$.first").value(false))

                .andExpect(jsonPath("$.last").value(true))

                .andExpect(jsonPath("$.filteredTotal")
                        .value(25000.00));

        ExpenseFilterDto filter = captureFilter();

        assertEquals(2, filter.getPage());

        assertEquals(5, filter.getSize());
    }

    // ==========================================
    // TC-06: ASCENDING SORTING
    // ==========================================

    @Test
    @DisplayName("TC-06: Forward ascending sorting")
    void shouldApplyAscendingSorting()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(
                        listRequest()
                                .param("sortBy", "amount")
                                .param("sortDir", "asc")
                )

                .andExpect(status().isOk());

        ExpenseFilterDto filter = captureFilter();

        assertEquals(
                "amount",
                filter.getSortBy()
        );

        assertEquals(
                "asc",
                filter.getSortDir()
        );
    }

    // ==========================================
    // TC-07: DESCENDING SORTING
    // ==========================================

    @Test
    @DisplayName("TC-07: Forward descending sorting")
    void shouldApplyDescendingSorting()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(
                        listRequest()
                                .param("sortBy", "title")
                                .param("sortDir", "desc")
                )

                .andExpect(status().isOk());

        ExpenseFilterDto filter = captureFilter();

        assertEquals(
                "title",
                filter.getSortBy()
        );

        assertEquals(
                "desc",
                filter.getSortDir()
        );
    }

    // ==========================================
    // TC-08: KEYWORD SEARCH
    // ==========================================

    @Test
    @DisplayName("TC-08: Forward keyword search")
    void shouldApplyKeywordSearch()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(
                        listRequest()
                                .param("keyword", "Books")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content[0].title")
                        .value("College Books"));

        ExpenseFilterDto filter = captureFilter();

        assertEquals(
                "Books",
                filter.getKeyword()
        );
    }

    // ==========================================
    // TC-09: CATEGORY FILTER
    // ==========================================

    @Test
    @DisplayName("TC-09: Forward category filter")
    void shouldApplyCategoryFilter()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(
                        listRequest()
                                .param("category", "Education")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content[0].category")
                        .value("Education"));

        ExpenseFilterDto filter = captureFilter();

        assertEquals(
                "Education",
                filter.getCategory()
        );
    }

    // ==========================================
    // TC-10: PAYMENT METHOD FILTER
    // ==========================================

    @Test
    @DisplayName("TC-10: Forward payment method filter")
    void shouldApplyPaymentMethodFilter()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(
                        listRequest()
                                .param("paymentMethod", "UPI")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content[0].paymentMethod")
                        .value("UPI"));

        ExpenseFilterDto filter = captureFilter();

        assertEquals(
                "UPI",
                filter.getPaymentMethod()
        );
    }

    // ==========================================
    // TC-11: DATE RANGE FILTER
    // ==========================================

    @Test
    @DisplayName("TC-11: Forward date range filter")
    void shouldApplyDateRangeFilter()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(
                        listRequest()

                                .param(
                                        "startDate",
                                        "2098-01-01"
                                )

                                .param(
                                        "endDate",
                                        "2098-01-31"
                                )
                )

                .andExpect(status().isOk());

        ExpenseFilterDto filter = captureFilter();

        assertEquals(
                LocalDate.of(2098, 1, 1),
                filter.getStartDate()
        );

        assertEquals(
                LocalDate.of(2098, 1, 31),
                filter.getEndDate()
        );

        assertTrue(
                filter.isDateRangeValid()
        );
    }

    // ==========================================
    // TC-12: AMOUNT RANGE FILTER
    // ==========================================

    @Test
    @DisplayName("TC-12: Forward amount range filter")
    void shouldApplyAmountRangeFilter()
            throws Exception {

        mockDefaultPage();

        mockMvc.perform(
                        listRequest()

                                .param("minAmount", "1000.00")

                                .param("maxAmount", "2000.00")
                )

                .andExpect(status().isOk());

        ExpenseFilterDto filter = captureFilter();

        assertMoney(
                "1000.00",
                filter.getMinAmount()
        );

        assertMoney(
                "2000.00",
                filter.getMaxAmount()
        );

        assertTrue(
                filter.isAmountRangeValid()
        );
    }

    // ==========================================
    // TC-13: COMBINED FILTERS
    // ==========================================

    @Test
    @DisplayName("TC-13: Forward combined search filters")
    void shouldApplyCombinedFilters()
            throws Exception {

        Page<Expense> page =
                new PageImpl<>(
                        List.of(expense),
                        PageRequest.of(0, 5),
                        1
                );

        mockPage(
                page,
                new BigDecimal("1500.00")
        );

        mockMvc.perform(
                        listRequest()

                                .param("keyword", "Books")

                                .param("category", "Education")

                                .param("paymentMethod", "UPI")

                                .param("startDate", "2098-01-01")

                                .param("endDate", "2098-01-31")

                                .param("minAmount", "1000.00")

                                .param("maxAmount", "2000.00")

                                .param("page", "0")

                                .param("size", "5")

                                .param("sortBy", "amount")

                                .param("sortDir", "asc")
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content.length()")
                        .value(1))

                .andExpect(jsonPath("$.filteredTotal")
                        .value(1500.00));

        ExpenseFilterDto filter = captureFilter();

        assertEquals("Books", filter.getKeyword());

        assertEquals("Education", filter.getCategory());

        assertEquals("UPI", filter.getPaymentMethod());

        assertEquals(
                LocalDate.of(2098, 1, 1),
                filter.getStartDate()
        );

        assertEquals(
                LocalDate.of(2098, 1, 31),
                filter.getEndDate()
        );

        assertMoney("1000.00", filter.getMinAmount());

        assertMoney("2000.00", filter.getMaxAmount());

        assertEquals(0, filter.getPage());

        assertEquals(5, filter.getSize());

        assertEquals("amount", filter.getSortBy());

        assertEquals("asc", filter.getSortDir());

        assertTrue(filter.isDateRangeValid());

        assertTrue(filter.isAmountRangeValid());
    }

    // ==========================================
    // TC-14: INVALID PAGINATION
    // ==========================================

    @Test
    @DisplayName("TC-14: Reject invalid pagination")
    void shouldRejectInvalidPagination()
            throws Exception {

        for (String page :
                List.of("-1", "100001", "invalid")) {

            mockMvc.perform(
                            listRequest()
                                    .param("page", page)
                    )

                    .andExpect(status().isBadRequest());
        }

        for (String size :
                List.of("0", "-1", "101", "invalid")) {

            mockMvc.perform(
                            listRequest()
                                    .param("size", size)
                    )

                    .andExpect(status().isBadRequest());
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-15: INVALID SORTING
    // ==========================================

    @Test
    @DisplayName("TC-15: Reject invalid sorting")
    void shouldRejectInvalidSorting()
            throws Exception {

        for (String sortBy :
                List.of("password", "user", "invalid")) {

            mockMvc.perform(
                            listRequest()
                                    .param("sortBy", sortBy)
                    )

                    .andExpect(status().isBadRequest());
        }

        for (String sortDir :
                List.of("ascending", "descending", "invalid")) {

            mockMvc.perform(
                            listRequest()
                                    .param("sortDir", sortDir)
                    )

                    .andExpect(status().isBadRequest());
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-16: INVALID DATE RANGE
    // ==========================================

    @Test
    @DisplayName("TC-16: Reject invalid date ranges")
    void shouldRejectInvalidDateRange()
            throws Exception {

        mockMvc.perform(
                        listRequest()

                                .param(
                                        "startDate",
                                        "2098-01-31"
                                )

                                .param(
                                        "endDate",
                                        "2098-01-01"
                                )
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        listRequest()

                                .param(
                                        "startDate",
                                        "invalid-date"
                                )
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        listRequest()

                                .param(
                                        "endDate",
                                        "invalid-date"
                                )
                )

                .andExpect(status().isBadRequest());

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-17: INVALID AMOUNT RANGE
    // ==========================================

    @Test
    @DisplayName("TC-17: Reject invalid amount ranges")
    void shouldRejectInvalidAmountRange()
            throws Exception {

        mockMvc.perform(
                        listRequest()

                                .param("minAmount", "2000.00")

                                .param("maxAmount", "1000.00")
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        listRequest()
                                .param("minAmount", "-1")
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        listRequest()
                                .param("maxAmount", "-1")
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        listRequest()
                                .param("minAmount", "1.123")
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        listRequest()
                                .param("maxAmount", "invalid")
                )

                .andExpect(status().isBadRequest());

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-18: GET EXPENSE BY ID
    // ==========================================

    @Test
    @DisplayName("TC-18: Get expense by ID")
    void shouldGetExpenseById()
            throws Exception {

        mockCurrentUser();

        when(expenseService.getExpenseById(
                101L,
                user
        )).thenReturn(expense);

        mockMvc.perform(
                        get(BASE_URL + "/101")
                                .principal(principal)
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id").value(101))

                .andExpect(jsonPath("$.title")
                        .value("College Books"))

                .andExpect(jsonPath("$.amount")
                        .value(1500.00))

                .andExpect(jsonPath("$.category")
                        .value("Education"))

                .andExpect(jsonPath("$.date").exists())

                .andExpect(jsonPath("$.paymentMethod")
                        .value("UPI"))

                .andExpect(jsonPath("$.user")
                        .doesNotExist());

        verify(expenseService)
                .getExpenseById(101L, user);

        verifyNoInteractions(transactionService);
    }

    // ==========================================
    // TC-19: EXPENSE NOT FOUND
    // ==========================================

    @Test
    @DisplayName("TC-19: Return 404 for missing expense")
    void shouldReturnNotFoundForMissingExpense()
            throws Exception {

        mockCurrentUser();

        when(expenseService.getExpenseById(
                999L,
                user
        )).thenThrow(expenseNotFound());

        mockMvc.perform(
                        get(BASE_URL + "/999")
                                .principal(principal)
                )

                .andExpect(status().isNotFound());

        verify(expenseService)
                .getExpenseById(999L, user);

        verifyNoInteractions(transactionService);
    }

    // ==========================================
    // TC-20: CREATE VALID EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-20: Create valid expense")
    void shouldCreateValidExpense()
            throws Exception {

        mockCurrentUser();

        when(expenseService.saveExpense(
                any(Expense.class),
                eq(user)
        )).thenAnswer(invocation -> {

            Expense submitted =
                    invocation.getArgument(0);

            assertNull(submitted.getId());

            submitted.setId(101L);

            submitted.setUser(user);

            return submitted;
        });

        String request = VALID_JSON.replace(
                "College Books",
                "  College Books  "
        );

        mockMvc.perform(createRequest(request))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        "Location",
                        BASE_URL + "/101"
                ))

                .andExpect(jsonPath("$.id").value(101))

                .andExpect(jsonPath("$.title")
                        .value("College Books"))

                .andExpect(jsonPath("$.amount")
                        .value(1500.00))

                .andExpect(jsonPath("$.category")
                        .value("Education"))

                .andExpect(jsonPath("$.paymentMethod")
                        .value("UPI"))

                .andExpect(jsonPath("$.user")
                        .doesNotExist());

        ArgumentCaptor<Expense> captor =
                ArgumentCaptor.forClass(Expense.class);

        verify(expenseService)
                .saveExpense(
                        captor.capture(),
                        eq(user)
                );

        Expense submitted = captor.getValue();

        assertEquals(
                "College Books",
                submitted.getTitle()
        );

        assertMoney(
                "1500.00",
                submitted.getAmount()
        );

        assertEquals(
                "Education",
                submitted.getCategory()
        );

        assertEquals(
                TEST_DATE,
                submitted.getDate()
        );

        assertEquals(
                "UPI",
                submitted.getPaymentMethod()
        );

        verifyNoInteractions(transactionService);
    }

    // ==========================================
    // TC-21: MISSING EXPENSE TITLE
    // ==========================================

    @Test
    @DisplayName("TC-21: Reject missing or invalid title")
    void shouldRejectInvalidTitle()
            throws Exception {

        String missingTitle =
                VALID_JSON.replace(
                        "\"title\": \"College Books\",",
                        ""
                );

        String blankTitle =
                VALID_JSON.replace(
                        "College Books",
                        "   "
                );

        String emptyTitle =
                VALID_JSON.replace(
                        "College Books",
                        ""
                );

        String longTitle =
                VALID_JSON.replace(
                        "College Books",
                        "A".repeat(151)
                );

        for (String request :
                List.of(
                        missingTitle,
                        blankTitle,
                        emptyTitle,
                        longTitle
                )) {

            mockMvc.perform(createRequest(request))

                    .andExpect(status().isBadRequest());
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-22: INVALID EXPENSE AMOUNT
    // ==========================================

    @Test
    @DisplayName("TC-22: Reject invalid expense amounts")
    void shouldRejectInvalidExpenseAmount()
            throws Exception {

        for (String amount :
                List.of(
                        "0",
                        "-100.00",
                        "0.001",
                        "1500.123",
                        "1000000000000.00",
                        "null"
                )) {

            String request =
                    VALID_JSON.replace(
                            "1500.00",
                            amount
                    );

            mockMvc.perform(createRequest(request))

                    .andExpect(status().isBadRequest());
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-23: MISSING REQUIRED FIELDS
    // ==========================================

    @Test
    @DisplayName("TC-23: Reject missing and invalid fields")
    void shouldRejectMissingRequiredFields()
            throws Exception {

        List<String> invalidRequests = List.of(

                "{}",

                VALID_JSON.replace(
                        "\"amount\": 1500.00,",
                        ""
                ),

                VALID_JSON.replace(
                        "\"category\": \"Education\",",
                        ""
                ),

                VALID_JSON.replace(
                        "\"date\": \"2098-01-15\",",
                        ""
                ),

                VALID_JSON.replace(
                        "\"paymentMethod\": \"UPI\"",
                        "\"paymentMethod\": null"
                ),

                VALID_JSON.replace(
                        "Education",
                        "InvalidCategory"
                ),

                VALID_JSON.replace(
                        "UPI",
                        "InvalidPayment"
                ),

                VALID_JSON.replace(
                        "2098-01-15",
                        "invalid-date"
                )
        );

        for (String request : invalidRequests) {

            mockMvc.perform(createRequest(request))

                    .andExpect(status().isBadRequest());
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-24: MALFORMED JSON REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-24: Reject malformed JSON requests")
    void shouldRejectMalformedJson()
            throws Exception {

        mockMvc.perform(
                        createRequest(
                                "{\"title\":"
                        )
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        createRequest(
                                "{\"amount\": not-a-number}"
                        )
                )

                .andExpect(status().isBadRequest());

        mockMvc.perform(
                        createRequest("")
                )

                .andExpect(status().isBadRequest());

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-25: UPDATE EXISTING EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-25: Update existing expense")
    void shouldUpdateExistingExpense()
            throws Exception {

        mockCurrentUser();

        when(expenseService.getExpenseById(
                101L,
                user
        )).thenReturn(expense);

        when(expenseService.saveExpense(
                same(expense),
                eq(user)
        )).thenReturn(expense);

        String updateJson = """
                {
                    "title": "Updated College Books",
                    "amount": 1800.00,
                    "category": "Education",
                    "date": "2098-01-20",
                    "paymentMethod": "Cash"
                }
                """;

        mockMvc.perform(
                        updateRequest(
                                101L,
                                updateJson
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id").value(101))

                .andExpect(jsonPath("$.title")
                        .value("Updated College Books"))

                .andExpect(jsonPath("$.amount")
                        .value(1800.00))

                .andExpect(jsonPath("$.category")
                        .value("Education"))

                .andExpect(jsonPath("$.paymentMethod")
                        .value("Cash"));

        assertEquals(
                Long.valueOf(101L),
                expense.getId()
        );

        assertEquals(
                "Updated College Books",
                expense.getTitle()
        );

        assertMoney(
                "1800.00",
                expense.getAmount()
        );

        assertEquals(
                LocalDate.of(2098, 1, 20),
                expense.getDate()
        );

        assertEquals(
                "Cash",
                expense.getPaymentMethod()
        );

        assertSame(
                user,
                expense.getUser()
        );

        InOrder order = inOrder(
                userService,
                expenseService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(expenseService)
                .getExpenseById(101L, user);

        order.verify(expenseService)
                .saveExpense(expense, user);

        verifyNoMoreInteractions(
                userService,
                expenseService
        );

        verifyNoInteractions(transactionService);
    }

    // ==========================================
    // TC-26: UPDATE NONEXISTENT EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-26: Reject update of missing expense")
    void shouldRejectUpdateOfMissingExpense()
            throws Exception {

        mockCurrentUser();

        when(expenseService.getExpenseById(
                999L,
                user
        )).thenThrow(expenseNotFound());

        mockMvc.perform(
                        updateRequest(
                                999L,
                                VALID_JSON
                        )
                )

                .andExpect(status().isNotFound());

        verify(expenseService)
                .getExpenseById(999L, user);

        verify(expenseService, never())
                .saveExpense(
                        any(Expense.class),
                        any(User.class)
                );

        verifyNoInteractions(transactionService);
    }

    // ==========================================
    // TC-27: DELETE EXISTING EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-27: Delete existing expense")
    void shouldDeleteExistingExpense()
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

        verify(expenseService)
                .deleteExpense(101L, user);

        verifyNoMoreInteractions(
                userService,
                expenseService
        );

        verifyNoInteractions(transactionService);
    }

    // ==========================================
    // TC-28: DELETE NONEXISTENT EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-28: Reject deletion of missing expense")
    void shouldRejectDeleteOfMissingExpense()
            throws Exception {

        mockCurrentUser();

        doThrow(expenseNotFound())

                .when(expenseService)

                .deleteExpense(
                        999L,
                        user
                );

        mockMvc.perform(
                        delete(BASE_URL + "/999")
                                .principal(principal)
                )

                .andExpect(status().isNotFound());

        verify(expenseService)
                .deleteExpense(999L, user);

        verifyNoInteractions(transactionService);
    }

    // ==========================================
    // TC-29: USER DATA ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-29: Protect authenticated user identity")
    void shouldProtectUserSpecificExpenses()
            throws Exception {

        mockDefaultPage();

        when(expenseService.getExpenseById(
                101L,
                user
        )).thenReturn(expense);

        when(expenseService.saveExpense(
                any(Expense.class),
                eq(user)
        )).thenAnswer(invocation -> {

            Expense submitted =
                    invocation.getArgument(0);

            assertTrue(
                    submitted.getUser() == null
                            || submitted.getUser() == user
            );

            if (submitted.getId() == null) {

                submitted.setId(102L);
            }

            submitted.setUser(user);

            return submitted;
        });

        // Attempt identity manipulation during listing.

        mockMvc.perform(
                        maliciousRequest(
                                listRequest()
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content[0].id")
                        .value(101))

                .andExpect(jsonPath("$.content[0].user")
                        .doesNotExist());

        // Attempt identity manipulation during retrieval.

        mockMvc.perform(
                        maliciousRequest(
                                get(BASE_URL + "/101")
                                        .principal(principal)
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id").value(101));

        // Attempt identity manipulation during creation.

        mockMvc.perform(
                        maliciousRequest(
                                createRequest(VALID_JSON)
                        )
                )

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.id").value(102));

        // Attempt identity manipulation during update.

        mockMvc.perform(
                        maliciousRequest(
                                updateRequest(
                                        101L,
                                        VALID_JSON
                                )
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id").value(101));

        // Attempt identity manipulation during deletion.

        mockMvc.perform(
                        maliciousRequest(
                                delete(BASE_URL + "/101")
                                        .principal(principal)
                        )
                )

                .andExpect(status().isNoContent());

        verify(userService, times(5))
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

        verify(transactionService)
                .searchExpenses(
                        eq(user),
                        any(ExpenseFilterDto.class)
                );

        verify(transactionService)
                .calculateFilteredTotal(
                        eq(user),
                        any(ExpenseFilterDto.class)
                );

        verify(expenseService, times(2))
                .getExpenseById(101L, user);

        verify(expenseService, times(2))
                .saveExpense(
                        any(Expense.class),
                        eq(user)
                );

        verify(expenseService)
                .deleteExpense(101L, user);

        verify(transactionService, never())
                .searchExpenses(
                        eq(anotherUser),
                        any(ExpenseFilterDto.class)
                );

        verify(transactionService, never())
                .calculateFilteredTotal(
                        eq(anotherUser),
                        any(ExpenseFilterDto.class)
                );

        verify(expenseService, never())
                .getExpenseById(
                        anyLong(),
                        eq(anotherUser)
                );

        verify(expenseService, never())
                .saveExpense(
                        any(Expense.class),
                        eq(anotherUser)
                );

        verify(expenseService, never())
                .deleteExpense(
                        anyLong(),
                        eq(anotherUser)
                );

        verifyNoMoreInteractions(
                userService,
                expenseService,
                transactionService
        );
    }

    // ==========================================
    // TC-30: CSRF TOKEN RESPONSE CONTRACT
    // ==========================================

    @Test
    @DisplayName("TC-30: Return CSRF token response contract")
    void shouldReturnCsrfTokenResponse() {

        DefaultCsrfToken csrfToken =
                new DefaultCsrfToken(

                        "X-XSRF-TOKEN",

                        "_csrf",

                        "fintrack-test-csrf-token"
                );

        ResponseEntity<Map<String, String>> response =
                expenseRestController.csrf(csrfToken);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        Map<String, String> body =
                response.getBody();

        assertNotNull(body);

        assertEquals(2, body.size());

        assertEquals(
                "X-XSRF-TOKEN",
                body.get("headerName")
        );

        assertEquals(
                "fintrack-test-csrf-token",
                body.get("token")
        );

        verifyNoServiceInteractions();
    }

    // ==========================================
    // HELPER: MOCK AUTHENTICATED USER
    // ==========================================

    private void mockCurrentUser() {

        when(userService.findByEmail(TEST_EMAIL))

                .thenReturn(user);
    }

    // ==========================================
    // HELPER: MOCK DEFAULT PAGE
    // ==========================================

    private void mockDefaultPage() {

        Page<Expense> page =
                new PageImpl<>(
                        List.of(expense),
                        PageRequest.of(0, 10),
                        1
                );

        mockPage(
                page,
                new BigDecimal("1500.00")
        );
    }

    // ==========================================
    // HELPER: MOCK PAGINATED RESPONSE
    // ==========================================

    private void mockPage(
            Page<Expense> page,
            BigDecimal filteredTotal
    ) {

        mockCurrentUser();

        when(transactionService.searchExpenses(

                eq(user),

                any(ExpenseFilterDto.class)

        )).thenReturn(page);

        when(transactionService.calculateFilteredTotal(

                eq(user),

                any(ExpenseFilterDto.class)

        )).thenReturn(filteredTotal);
    }

    // ==========================================
    // HELPER: CAPTURE FILTER DTO
    // ==========================================

    private ExpenseFilterDto captureFilter() {

        ArgumentCaptor<ExpenseFilterDto> captor =
                ArgumentCaptor.forClass(
                        ExpenseFilterDto.class
                );

        verify(transactionService)
                .searchExpenses(
                        eq(user),
                        captor.capture()
                );

        ExpenseFilterDto filter =
                captor.getValue();

        verify(transactionService)
                .calculateFilteredTotal(
                        eq(user),
                        same(filter)
                );

        return filter;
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
    // HELPER: CREATE EXPENSE
    // ==========================================

    private Expense createExpense(
            Long id,
            String title,
            String amount,
            String category,
            LocalDate date,
            String paymentMethod,
            User owner
    ) {

        Expense result = new Expense();

        result.setId(id);

        result.setTitle(title);

        result.setAmount(
                new BigDecimal(amount)
        );

        result.setCategory(category);

        result.setDate(date);

        result.setPaymentMethod(paymentMethod);

        result.setUser(owner);

        return result;
    }

    // ==========================================
    // HELPER: LIST REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder listRequest() {

        return get(BASE_URL)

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

        return put(
                BASE_URL + "/" + id
        )

                .principal(principal)

                .contentType(MediaType.APPLICATION_JSON)

                .accept(MediaType.APPLICATION_JSON)

                .content(json);
    }

    // ==========================================
    // HELPER: MALICIOUS IDENTITY PARAMETERS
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
    // HELPER: EXPENSE NOT FOUND
    // ==========================================

    private ResponseStatusException expenseNotFound() {

        return new ResponseStatusException(

                HttpStatus.NOT_FOUND,

                "Expense not found"
        );
    }

    // ==========================================
    // HELPER: VERIFY NO SERVICE INTERACTIONS
    // ==========================================

    private void verifyNoServiceInteractions() {

        verifyNoInteractions(

                userService,

                expenseService,

                transactionService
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
