
package com.expensetracker.controller;

import com.expensetracker.dto.ExpenseFilterDto;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;
import com.expensetracker.service.TransactionService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BindingResult;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Transaction Controller Tests")
class TransactionControllerTest {

    @Mock
    private TransactionService transactionService;

    @Mock
    private UserService userService;

    @InjectMocks
    private TransactionController transactionController;

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;
    private User user;
    private User anotherUser;
    private Principal principal;

    private static final String TEST_EMAIL =
            "transaction-test@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Transaction User";

    private static final String VALIDATION_ERROR =
            "Please enter valid search and filter values.";

    @BeforeEach
    void setUp() {
        user = createUser(1L, TEST_NAME, TEST_EMAIL);

        anotherUser = createUser(
                2L,
                "Another User",
                "another@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        InternalResourceViewResolver resolver =
                new InternalResourceViewResolver();

        resolver.setPrefix("/templates/");
        resolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(transactionController)
                .setValidator(validator)
                .setViewResolvers(resolver)
                .build();
    }

    @AfterEach
    void tearDown() {
        if (validator != null) {
            validator.close();
        }
    }

    // TC-01: Transaction dashboard

    @Test
    @DisplayName("TC-01: Display transaction dashboard")
    void shouldDisplayTransactionDashboard() throws Exception {
        mockDefaultResults();

        mockMvc.perform(transactionRequest())
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(
                        "filter",
                        "userName",
                        "categories",
                        "paymentMethods",
                        "expensePage",
                        "expenses",
                        "filteredTotal",
                        "totalElements",
                        "currentPage",
                        "totalPages",
                        "startRecord",
                        "endRecord"
                ))
                .andExpect(model().attribute(
                        "totalElements", 2L))
                .andExpect(model().attribute(
                        "startRecord", 1L))
                .andExpect(model().attribute(
                        "endRecord", 2L));

        verify(userService).findByEmail(TEST_EMAIL);

        verify(transactionService).searchExpenses(
                eq(user), any(ExpenseFilterDto.class));

        verify(transactionService).calculateFilteredTotal(
                eq(user), any(ExpenseFilterDto.class));
    }

    // TC-02: Correct Thymeleaf view

    @Test
    @DisplayName("TC-02: Return correct transaction view")
    void shouldReturnTransactionView() throws Exception {
        mockDefaultResults();

        mockMvc.perform(transactionRequest())
                .andExpect(status().isOk())
                .andExpect(view().name("transactions"))
                .andExpect(forwardedUrl(
                        "/templates/transactions.html"));
    }

    // TC-03: Authenticated user and filter options

    @Test
    @DisplayName("TC-03: Display user and filter options")
    void shouldDisplayUserAndFilterOptions() throws Exception {
        mockDefaultResults();

        mockMvc.perform(transactionRequest())
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "userName", TEST_NAME))
                .andExpect(model().attribute(
                        "categories",
                        List.of(
                                "Food", "Travel", "Shopping",
                                "Education", "Health", "Bills",
                                "Entertainment", "Other"
                        )
                ))
                .andExpect(model().attribute(
                        "paymentMethods",
                        List.of(
                                "Cash", "UPI", "Debit Card",
                                "Credit Card", "Net Banking"
                        )
                ));

        verify(userService).findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());
    }

    // TC-04: Default filters

    @Test
    @DisplayName("TC-04: Apply default filter configuration")
    void shouldApplyDefaultFilters() throws Exception {
        mockDefaultResults();

        mockMvc.perform(transactionRequest())
                .andExpect(status().isOk())
                .andExpect(model().attributeHasNoErrors("filter"));

        ExpenseFilterDto filter = captureFilter();

        assertAll(
                () -> assertEquals(0, filter.getPage()),
                () -> assertEquals(10, filter.getSize()),
                () -> assertEquals("date", filter.getSortBy()),
                () -> assertEquals("desc", filter.getSortDir()),
                () -> assertNull(filter.getKeyword()),
                () -> assertNull(filter.getCategory()),
                () -> assertNull(filter.getPaymentMethod()),
                () -> assertNull(filter.getStartDate()),
                () -> assertNull(filter.getEndDate()),
                () -> assertNull(filter.getMinAmount()),
                () -> assertNull(filter.getMaxAmount())
        );
    }

    // TC-05: Keyword search

    @Test
    @DisplayName("TC-05: Bind keyword search")
    void shouldSearchByKeyword() throws Exception {
        mockDefaultResults();

        mockMvc.perform(transactionRequest()
                        .param("keyword", "Grocery"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasNoErrors("filter"));

        ExpenseFilterDto filter = captureFilter();

        assertEquals("Grocery", filter.getKeyword());

        verify(transactionService)
                .calculateFilteredTotal(eq(user), same(filter));
    }

    // TC-06: Category filter

    @Test
    @DisplayName("TC-06: Bind expense category filter")
    void shouldFilterByCategory() throws Exception {
        Expense food = createExpense(
                1L, "Grocery", "2000.00", "Food", "UPI");

        mockResults(
                new PageImpl<>(
                        List.of(food),
                        PageRequest.of(0, 10),
                        1
                ),
                new BigDecimal("2000.00")
        );

        mockMvc.perform(transactionRequest()
                        .param("category", "Food"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "expenses", List.of(food)))
                .andExpect(model().attribute(
                        "totalElements", 1L));

        assertEquals("Food", captureFilter().getCategory());
    }

    // TC-07: Payment method filter

    @Test
    @DisplayName("TC-07: Bind payment method filter")
    void shouldFilterByPaymentMethod() throws Exception {
        Expense expense = createExpense(
                1L, "Grocery", "2000.00", "Food", "UPI");

        mockResults(
                new PageImpl<>(
                        List.of(expense),
                        PageRequest.of(0, 10),
                        1
                ),
                new BigDecimal("2000.00")
        );

        mockMvc.perform(transactionRequest()
                        .param("paymentMethod", "UPI"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "expenses", List.of(expense)));

        assertEquals("UPI",
                captureFilter().getPaymentMethod());
    }

    // TC-08: Date range filter

    @Test
    @DisplayName("TC-08: Bind valid date range")
    void shouldFilterByDateRange() throws Exception {
        mockDefaultResults();

        mockMvc.perform(transactionRequest()
                        .param("startDate", "2098-01-01")
                        .param("endDate", "2098-01-31"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasNoErrors("filter"));

        ExpenseFilterDto filter = captureFilter();

        assertEquals(
                LocalDate.of(2098, 1, 1),
                filter.getStartDate()
        );

        assertEquals(
                LocalDate.of(2098, 1, 31),
                filter.getEndDate()
        );

        assertTrue(filter.isDateRangeValid());
    }

    // TC-09: Amount range filter

    @Test
    @DisplayName("TC-09: Bind valid amount range")
    void shouldFilterByAmountRange() throws Exception {
        mockDefaultResults();

        mockMvc.perform(transactionRequest()
                        .param("minAmount", "100.00")
                        .param("maxAmount", "5000.00"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasNoErrors("filter"));

        ExpenseFilterDto filter = captureFilter();

        assertMoney("100.00", filter.getMinAmount());
        assertMoney("5000.00", filter.getMaxAmount());
        assertTrue(filter.isAmountRangeValid());
    }

    // TC-10: Pagination and corrected page number

    @Test
    @DisplayName("TC-10: Display pagination and corrected page")
    void shouldHandlePagination() throws Exception {
        Expense first = createExpense(
                11L, "Food", "500.00", "Food", "UPI");

        Expense second = createExpense(
                12L, "Travel", "700.00", "Travel", "Cash");

        Page<Expense> page = new PageImpl<>(
                List.of(first, second),
                PageRequest.of(2, 5),
                12
        );

        mockCurrentUser();

        when(transactionService.searchExpenses(
                eq(user), any(ExpenseFilterDto.class)))
                .thenAnswer(invocation -> {
                    ExpenseFilterDto filter =
                            invocation.getArgument(1);

                    assertEquals(99, filter.getPage());
                    assertEquals(5, filter.getSize());

                    return page;
                });

        when(transactionService.calculateFilteredTotal(
                eq(user), any(ExpenseFilterDto.class)))
                .thenReturn(new BigDecimal("12000.00"));

        MvcResult result = mockMvc.perform(
                        transactionRequest()
                                .param("page", "99")
                                .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "expensePage", page))
                .andExpect(model().attribute(
                        "currentPage", 2))
                .andExpect(model().attribute(
                        "totalPages", 3))
                .andExpect(model().attribute(
                        "totalElements", 12L))
                .andExpect(model().attribute(
                        "startRecord", 11L))
                .andExpect(model().attribute(
                        "endRecord", 12L))
                .andReturn();

        ExpenseFilterDto filter = assertInstanceOf(
                ExpenseFilterDto.class,
                getModelAttribute(result, "filter")
        );

        assertEquals(2, filter.getPage());
        assertEquals(5, filter.getSize());

        verify(transactionService).searchExpenses(
                eq(user), same(filter));

        verify(transactionService).calculateFilteredTotal(
                eq(user), same(filter));
    }

    // TC-11: Sorting

    @Test
    @DisplayName("TC-11: Bind sorting fields and directions")
    void shouldHandleSorting() throws Exception {
        mockCurrentUser();

        when(transactionService.searchExpenses(
                eq(user), any(ExpenseFilterDto.class)))
                .thenAnswer(invocation -> {
                    ExpenseFilterDto filter =
                            invocation.getArgument(1);

                    Sort.Direction direction =
                            "asc".equals(filter.getSortDir())
                                    ? Sort.Direction.ASC
                                    : Sort.Direction.DESC;

                    return new PageImpl<Expense>(
                            List.of(),
                            PageRequest.of(
                                    0,
                                    10,
                                    Sort.by(
                                            direction,
                                            filter.getSortBy()
                                    )
                            ),
                            0
                    );
                });

        when(transactionService.calculateFilteredTotal(
                eq(user), any(ExpenseFilterDto.class)))
                .thenReturn(BigDecimal.ZERO);

        for (String field :
                List.of("date", "amount", "title", "category")) {

            for (String direction : List.of("asc", "desc")) {

                MvcResult result = mockMvc.perform(
                                transactionRequest()
                                        .param("sortBy", field)
                                        .param("sortDir", direction))
                        .andExpect(status().isOk())
                        .andExpect(model()
                                .attributeHasNoErrors("filter"))
                        .andReturn();

                ExpenseFilterDto filter = assertInstanceOf(
                        ExpenseFilterDto.class,
                        getModelAttribute(result, "filter")
                );

                assertEquals(field, filter.getSortBy());
                assertEquals(direction, filter.getSortDir());
            }
        }

        ArgumentCaptor<ExpenseFilterDto> captor =
                ArgumentCaptor.forClass(ExpenseFilterDto.class);

        verify(transactionService, times(8))
                .searchExpenses(eq(user), captor.capture());

        List<ExpenseFilterDto> filters = captor.getAllValues();

        int index = 0;

        for (String field :
                List.of("date", "amount", "title", "category")) {

            for (String direction : List.of("asc", "desc")) {
                ExpenseFilterDto filter = filters.get(index++);

                assertEquals(field, filter.getSortBy());
                assertEquals(direction, filter.getSortDir());
            }
        }

        verify(transactionService, times(8))
                .calculateFilteredTotal(
                        eq(user), any(ExpenseFilterDto.class));
    }

    // TC-12: Invalid filter validation

    @Test
    @DisplayName("TC-12: Reject invalid filter parameters")
    void shouldRejectInvalidFilters() throws Exception {
        mockCurrentUser();

        assertInvalidFilter(
                transactionRequest().param("page", "-1"),
                "page", "Min");

        assertInvalidFilter(
                transactionRequest().param("page", "100001"),
                "page", "Max");

        assertInvalidFilter(
                transactionRequest().param("size", "0"),
                "size", "Min");

        assertInvalidFilter(
                transactionRequest().param("size", "101"),
                "size", "Max");

        assertInvalidFilter(
                transactionRequest().param("sortBy", "password"),
                "sortBy", "Pattern");

        assertInvalidFilter(
                transactionRequest().param("sortDir", "invalid"),
                "sortDir", "Pattern");

        assertInvalidFilter(
                transactionRequest().param("minAmount", "-1"),
                "minAmount", "DecimalMin");

        assertInvalidFilter(
                transactionRequest().param("maxAmount", "100.123"),
                "maxAmount", "Digits");

        assertInvalidFilter(
                transactionRequest().param("minAmount", "invalid"),
                "minAmount", "typeMismatch");

        assertInvalidFilter(
                transactionRequest().param("startDate", "invalid"),
                "startDate", "typeMismatch");

        assertInvalidFilter(
                transactionRequest()
                        .param("keyword", "a".repeat(151)),
                "keyword", "Size");

        assertInvalidFilter(
                transactionRequest()
                        .param("category", "a".repeat(101)),
                "category", "Size");

        assertInvalidFilter(
                transactionRequest()
                        .param("paymentMethod", "a".repeat(101)),
                "paymentMethod", "Size");

        assertInvalidFilter(
                transactionRequest()
                        .param("startDate", "2098-02-01")
                        .param("endDate", "2098-01-01"),
                "dateRangeValid", "AssertTrue");

        assertInvalidFilter(
                transactionRequest()
                        .param("minAmount", "5000")
                        .param("maxAmount", "1000"),
                "amountRangeValid", "AssertTrue");

        verifyNoInteractions(transactionService);
    }

    // TC-13: Total of all matching transactions

    @Test
    @DisplayName("TC-13: Display total across all matching pages")
    void shouldDisplayFilteredTotal() throws Exception {
        Expense expense = createExpense(
                1L, "Grocery", "2000.00", "Food", "UPI");

        Page<Expense> page = new PageImpl<>(
                List.of(expense),
                PageRequest.of(0, 1),
                5
        );

        mockResults(page, new BigDecimal("15000.00"));

        MvcResult result = mockMvc.perform(
                        transactionRequest()
                                .param("category", "Food")
                                .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "filteredTotal",
                        new BigDecimal("15000.00")))
                .andExpect(model().attribute(
                        "totalElements", 5L))
                .andExpect(model().attribute(
                        "totalPages", 5))
                .andExpect(model().attribute(
                        "startRecord", 1L))
                .andExpect(model().attribute(
                        "endRecord", 1L))
                .andReturn();

        BigDecimal filteredTotal = assertInstanceOf(
                BigDecimal.class,
                getModelAttribute(result, "filteredTotal")
        );

        assertMoney("15000.00", filteredTotal);

        assertTrue(
                filteredTotal.compareTo(expense.getAmount()) > 0
        );

        ExpenseFilterDto filter = captureFilter();

        assertEquals("Food", filter.getCategory());

        verify(transactionService).calculateFilteredTotal(
                eq(user), same(filter));
    }

    // TC-14: Empty search results

    @Test
    @DisplayName("TC-14: Display empty transaction results safely")
    void shouldDisplayEmptyResults() throws Exception {
        Page<Expense> emptyPage = new PageImpl<>(
                List.of(),
                PageRequest.of(0, 10),
                0
        );

        mockResults(emptyPage, BigDecimal.ZERO);

        mockMvc.perform(transactionRequest()
                        .param("keyword", "NoMatchingExpense"))
                .andExpect(status().isOk())
                .andExpect(view().name("transactions"))
                .andExpect(model().attribute(
                        "expensePage", emptyPage))
                .andExpect(model().attribute(
                        "expenses", List.of()))
                .andExpect(model().attribute(
                        "filteredTotal", BigDecimal.ZERO))
                .andExpect(model().attribute(
                        "totalElements", 0L))
                .andExpect(model().attribute(
                        "currentPage", 0))
                .andExpect(model().attribute(
                        "totalPages", 0))
                .andExpect(model().attribute(
                        "startRecord", 0L))
                .andExpect(model().attribute(
                        "endRecord", 0L))
                .andExpect(model()
                        .attributeDoesNotExist("error"));

        assertEquals(
                "NoMatchingExpense",
                captureFilter().getKeyword()
        );
    }

    // TC-15: Authenticated user isolation

    @Test
    @DisplayName("TC-15: Protect transaction user identity")
    void shouldProtectUserTransactions() throws Exception {
        mockDefaultResults();

        MvcResult result = mockMvc.perform(
                        transactionRequest()
                                .param("keyword", "Grocery")
                                .param("userId", "2")
                                .param("user.id", "2")
                                .param("email", anotherUser.getEmail())
                                .param("user.email", anotherUser.getEmail())
                                .param("role", "ROLE_ADMIN")
                                .param("user.role", "ROLE_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "userName", TEST_NAME))
                .andExpect(model()
                        .attributeHasNoErrors("filter"))
                .andReturn();

        BindingResult binding = getBindingResult(result);

        List<String> suppressed = Arrays.asList(
                binding.getSuppressedFields()
        );

        assertTrue(suppressed.containsAll(List.of(
                "userId",
                "user.id",
                "email",
                "user.email",
                "role",
                "user.role"
        )));

        ArgumentCaptor<ExpenseFilterDto> captor =
                ArgumentCaptor.forClass(ExpenseFilterDto.class);

        InOrder order = inOrder(
                userService, transactionService);

        order.verify(userService).findByEmail(TEST_EMAIL);

        order.verify(transactionService)
                .searchExpenses(eq(user), captor.capture());

        ExpenseFilterDto filter = captor.getValue();

        assertEquals("Grocery", filter.getKeyword());

        order.verify(transactionService)
                .calculateFilteredTotal(eq(user), same(filter));

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());

        verify(transactionService, never())
                .searchExpenses(
                        eq(anotherUser),
                        any(ExpenseFilterDto.class));

        verify(transactionService, never())
                .calculateFilteredTotal(
                        eq(anotherUser),
                        any(ExpenseFilterDto.class));

        verifyNoMoreInteractions(
                userService, transactionService);
    }

    // Helper methods

    private void mockCurrentUser() {
        when(userService.findByEmail(TEST_EMAIL))
                .thenReturn(user);
    }

    private void mockDefaultResults() {
        Expense food = createExpense(
                1L, "Grocery", "2000.00", "Food", "UPI");

        Expense travel = createExpense(
                2L, "Bus Ticket", "1500.00", "Travel", "Cash");

        Page<Expense> page = new PageImpl<>(
                List.of(food, travel),
                PageRequest.of(0, 10),
                2
        );

        mockResults(page, new BigDecimal("3500.00"));
    }

    private void mockResults(
            Page<Expense> page,
            BigDecimal total) {

        mockCurrentUser();

        when(transactionService.searchExpenses(
                eq(user), any(ExpenseFilterDto.class)))
                .thenReturn(page);

        when(transactionService.calculateFilteredTotal(
                eq(user), any(ExpenseFilterDto.class)))
                .thenReturn(total);
    }

    private User createUser(
            Long id, String name, String email) {

        User result = new User();

        result.setId(id);
        result.setName(name);
        result.setEmail(email);
        result.setPassword("test-encoded-password");
        result.setRole("ROLE_USER");

        return result;
    }

    private Expense createExpense(
            Long id,
            String title,
            String amount,
            String category,
            String paymentMethod) {

        Expense expense = new Expense();

        expense.setId(id);
        expense.setTitle(title);
        expense.setAmount(new BigDecimal(amount));
        expense.setCategory(category);
        expense.setPaymentMethod(paymentMethod);
        expense.setDate(LocalDate.of(2098, 1, 15));
        expense.setUser(user);

        return expense;
    }

    private MockHttpServletRequestBuilder transactionRequest() {
        return get("/transactions").principal(principal);
    }

    private ExpenseFilterDto captureFilter() {
        ArgumentCaptor<ExpenseFilterDto> captor =
                ArgumentCaptor.forClass(ExpenseFilterDto.class);

        verify(transactionService)
                .searchExpenses(eq(user), captor.capture());

        return captor.getValue();
    }

    private Object getModelAttribute(
            MvcResult result, String attribute) {

        assertNotNull(result.getModelAndView());

        Map<String, Object> model =
                result.getModelAndView().getModel();

        assertTrue(
                model.containsKey(attribute),
                "Missing model attribute: " + attribute
        );

        return model.get(attribute);
    }

    private BindingResult getBindingResult(MvcResult result) {
        return assertInstanceOf(
                BindingResult.class,
                getModelAttribute(
                        result,
                        BindingResult.MODEL_KEY_PREFIX + "filter"
                )
        );
    }

    private ResultMatcher hasFieldErrorCode(
            String field, String expectedCode) {

        return result -> {
            BindingResult binding = getBindingResult(result);

            assertTrue(
                    binding.getFieldErrors(field)
                            .stream()
                            .anyMatch(error ->
                                    expectedCode.equals(
                                            error.getCode())),
                    () -> "Expected " + expectedCode
                            + " for " + field
                            + "; actual errors: "
                            + binding.getFieldErrors(field)
            );
        };
    }

    private void assertInvalidFilter(
            MockHttpServletRequestBuilder request,
            String field,
            String code) throws Exception {

        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("transactions"))
                .andExpect(model().attribute(
                        "error", VALIDATION_ERROR))
                .andExpect(hasFieldErrorCode(field, code))
                .andExpect(model().attribute(
                        "expenses", List.of()))
                .andExpect(model().attribute(
                        "filteredTotal", BigDecimal.ZERO))
                .andExpect(model().attribute(
                        "totalElements", 0L))
                .andExpect(model().attribute(
                        "currentPage", 0))
                .andExpect(model().attribute(
                        "totalPages", 0))
                .andExpect(model().attribute(
                        "startRecord", 0L))
                .andExpect(model().attribute(
                        "endRecord", 0L))
                .andExpect(result -> {
                    Page<?> page = assertInstanceOf(
                            Page.class,
                            getModelAttribute(result, "expensePage")
                    );

                    assertTrue(page.isEmpty());
                });
    }

    private void assertMoney(
            String expected, BigDecimal actual) {

        assertNotNull(actual);

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                "Expected: " + expected + ", Actual: " + actual
        );
    }
}
