package com.expensetracker.integration;

import com.expensetracker.entity.User;
import com.expensetracker.entity.Expense;

import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.ExpenseRepository;

import com.expensetracker.service.ExpenseService;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.http.MediaType;

import org.springframework.mock.web.MockHttpSession;

import org.springframework.test.context.ActiveProfiles;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;

import java.math.BigDecimal;

import java.sql.Connection;
import java.sql.SQLException;

import java.time.LocalDate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;

import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:fintrack_expense_integration_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.open-in-view=false",
                "spring.thymeleaf.cache=false",
                "springdoc.api-docs.enabled=false",
                "springdoc.swagger-ui.enabled=false",
                "spring.devtools.restart.enabled=false"
        }
)
@ActiveProfiles("test")
@DisplayName("FinTrack Expense Management Integration Tests")
class ExpenseManagementIntegrationTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private DataSource dataSource;

    private MockMvc mockMvc;

    private final List<String> testEmails =
            new ArrayList<>();

    private static final String TEST_PASSWORD =
            "FinTrack@ExpenseIntegration123";

    private static final String TEST_DATE =
            "2098-03-15";

    private static final String ORIGINAL_TITLE =
            "Integration Grocery Expense";

    private static final String UPDATED_TITLE =
            "Updated Travel Expense";

    private static final String API_EXPENSE_URL =
            "/api/v1/expenses";

    private static final String API_CSRF_URL =
            "/api/v1/csrf";

    private static final String CSRF_COOKIE =
            "XSRF-TOKEN";

    private static final String CSRF_HEADER =
            "X-XSRF-TOKEN";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws SQLException {

        verifyIsolatedTestDatabase();

        testEmails.clear();

        mockMvc = MockMvcBuilders
                .webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();
    }

    // ==========================================
    // TEST CLEANUP
    // ==========================================

    @AfterEach
    void tearDown() throws SQLException {

        verifyIsolatedTestDatabase();

        for (String email : testEmails) {

            userRepository.findByEmail(email)
                    .ifPresent(user -> {

                        expenseRepository.deleteAll(
                                expenseRepository
                                        .findByUserIdOrderByDateDescIdDesc(
                                                user.getId()
                                        )
                        );

                        expenseRepository.flush();

                        userRepository.deleteById(
                                user.getId()
                        );

                        userRepository.flush();
                    });
        }

        testEmails.clear();
    }

    // ==========================================
    // TC-01: EXPENSE CREATION FORM
    // ==========================================

    @Test
    @DisplayName("TC-01: Registered user can access expense creation form")
    void shouldAccessExpenseCreationForm()
            throws Exception {

        User user = registerUser(
                "Expense Form User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        MvcResult result = mockMvc.perform(
                        get("/expenses/add")
                                .session(session)
                )

                .andExpect(status().isOk())

                .andExpect(
                        model().attributeExists("expense")
                )

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                )

                .andReturn();

        assertNotNull(result.getModelAndView());

        Object modelExpense =
                result.getModelAndView()
                        .getModel()
                        .get("expense");

        Expense expense = assertInstanceOf(
                Expense.class,
                modelExpense
        );

        assertNull(expense.getId());

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-02: WEB EXPENSE CREATION
    // ==========================================

    @Test
    @DisplayName("TC-02: Web expense creation persists financial record")
    void shouldCreateExpenseThroughWeb()
            throws Exception {

        User user = registerUser(
                "Web Expense User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        Expense expense = createWebExpense(
                user,
                session,
                ORIGINAL_TITLE,
                "500.00",
                "Food",
                "UPI"
        );

        assertNotNull(expense.getId());

        assertEquals(
                ORIGINAL_TITLE,
                expense.getTitle()
        );

        assertMoney(
                "500.00",
                expense.getAmount()
        );

        assertEquals(
                "Food",
                expense.getCategory()
        );

        assertEquals(
                LocalDate.parse(TEST_DATE),
                expense.getDate()
        );

        assertEquals(
                "UPI",
                expense.getPaymentMethod()
        );

        assertTrue(
                expenseRepository
                        .findByIdAndUserId(
                                expense.getId(),
                                user.getId()
                        )
                        .isPresent()
        );

        assertExpenseCount(user, 1);
    }

    // ==========================================
    // TC-03: WEB EXPENSE UPDATE
    // ==========================================

    @Test
    @DisplayName("TC-03: Web expense editing updates existing database record")
    void shouldUpdateExpenseThroughWeb()
            throws Exception {

        User user = registerUser(
                "Web Update User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        Expense originalExpense =
                createWebExpense(
                        user,
                        session,
                        ORIGINAL_TITLE,
                        "500.00",
                        "Food",
                        "UPI"
                );

        Long originalId =
                originalExpense.getId();

        MvcResult editResult = mockMvc.perform(
                        get(
                                "/expenses/edit/"
                                        + originalId
                        )

                                .session(session)
                )

                .andExpect(status().isOk())

                .andExpect(
                        model().attributeExists("expense")
                )

                .andReturn();

        assertNotNull(
                editResult.getModelAndView()
        );

        Expense formExpense = assertInstanceOf(
                Expense.class,

                editResult.getModelAndView()
                        .getModel()
                        .get("expense")
        );

        assertEquals(
                originalId,
                formExpense.getId()
        );

        mockMvc.perform(
                        post("/expenses/save")

                                .session(session)

                                .with(csrf())

                                .param(
                                        "id",
                                        originalId.toString()
                                )

                                .param(
                                        "title",
                                        UPDATED_TITLE
                                )

                                .param("amount", "850.00")

                                .param("category", "Travel")

                                .param("date", TEST_DATE)

                                .param(
                                        "paymentMethod",
                                        "Cash"
                                )
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/"));

        Expense updatedExpense =
                findOwnedExpense(
                        user,
                        originalId
                );

        assertEquals(
                originalId,
                updatedExpense.getId()
        );

        assertEquals(
                UPDATED_TITLE,
                updatedExpense.getTitle()
        );

        assertMoney(
                "850.00",
                updatedExpense.getAmount()
        );

        assertEquals(
                "Travel",
                updatedExpense.getCategory()
        );

        assertEquals(
                "Cash",
                updatedExpense.getPaymentMethod()
        );

        assertExpenseCount(user, 1);
    }

    // ==========================================
    // TC-04: WEB EXPENSE DELETION
    // ==========================================

    @Test
    @DisplayName("TC-04: Web expense deletion removes persisted record")
    void shouldDeleteExpenseThroughWeb()
            throws Exception {

        User user = registerUser(
                "Web Delete User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        Expense expense = createWebExpense(
                user,
                session,
                ORIGINAL_TITLE,
                "500.00",
                "Food",
                "UPI"
        );

        assertExpenseCount(user, 1);

        mockMvc.perform(
                        post(
                                "/expenses/delete/"
                                        + expense.getId()
                        )

                                .session(session)

                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/"));

        assertFalse(
                expenseRepository.existsById(
                        expense.getId()
                )
        );

        assertExpenseCount(user, 0);

        assertMoney(
                "0.00",
                expenseService.getTotalExpenses(user)
        );
    }

    // ==========================================
    // TC-05: EMPTY TITLE VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-05: Empty expense title prevents database persistence")
    void shouldRejectEmptyExpenseTitle()
            throws Exception {

        User user = registerUser(
                "Title Validation User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        performWebExpenseSave(
                session,
                "",
                "500.00",
                "Food",
                "UPI"
        )

                .andExpect(status().isOk())

                .andExpect(
                        model().attributeHasFieldErrors(
                                "expense",
                                "title"
                        )
                );

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-06: NEGATIVE AMOUNT VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-06: Negative expense amount prevents database persistence")
    void shouldRejectNegativeExpenseAmount()
            throws Exception {

        User user = registerUser(
                "Amount Validation User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        performWebExpenseSave(
                session,
                ORIGINAL_TITLE,
                "-100.00",
                "Food",
                "UPI"
        )

                .andExpect(status().isOk())

                .andExpect(
                        model().attributeHasFieldErrors(
                                "expense",
                                "amount"
                        )
                );

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-07: MULTIPLE EXPENSES AND TOTAL
    // ==========================================

    @Test
    @DisplayName("TC-07: Multiple expenses produce accurate financial total")
    void shouldCalculateTotalForMultipleExpenses()
            throws Exception {

        User user = registerUser(
                "Expense Total User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        createWebExpense(
                user,
                session,
                "Grocery Expense",
                "500.00",
                "Food",
                "UPI"
        );

        createWebExpense(
                user,
                session,
                "Transport Expense",
                "750.50",
                "Travel",
                "Cash"
        );

        createWebExpense(
                user,
                session,
                "Electricity Bill",
                "1249.50",
                "Bills",
                "Net Banking"
        );

        assertExpenseCount(user, 3);

        assertEquals(
                3,
                expenseService.getAllExpenses(user).size()
        );

        assertMoney(
                "2500.00",
                expenseService.getTotalExpenses(user)
        );

        mockMvc.perform(
                        get("/")
                                .session(session)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                );
    }

    // ==========================================
    // TC-08: REST API EXPENSE CREATION
    // ==========================================

    @Test
    @DisplayName("TC-08: REST API creates expense using real CSRF credentials")
    void shouldCreateExpenseThroughRestApi()
            throws Exception {

        User user = registerUser(
                "API Expense Creation User"
        );

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        MvcResult result = mockMvc.perform(
                        post(API_EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(credentials.cookie())

                                .header(
                                        CSRF_HEADER,
                                        credentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )

                .andExpect(status().isCreated())

                .andExpect(
                        jsonPath("$.id").isNumber()
                )

                .andExpect(
                        jsonPath("$.title")
                                .value(ORIGINAL_TITLE)
                )

                .andExpect(
                        jsonPath("$.amount").value(500.00)
                )

                .andExpect(
                        jsonPath("$.category").value("Food")
                )

                .andExpect(
                        jsonPath("$.date").value(TEST_DATE)
                )

                .andExpect(
                        jsonPath("$.paymentMethod").value("UPI")
                )

                .andReturn();

        assertExpenseCount(user, 1);

        Expense storedExpense =
                expenseRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        )
                        .get(0);

        assertEquals(
                API_EXPENSE_URL + "/" + storedExpense.getId(),

                result.getResponse()
                        .getHeader("Location")
        );

        assertMoney(
                "500.00",
                storedExpense.getAmount()
        );

        assertNull(
                result.getRequest().getSession(false)
        );
    }

    // ==========================================
    // TC-09: REST API EXPENSE RETRIEVAL
    // ==========================================

    @Test
    @DisplayName("TC-09: REST API retrieves persisted expense and collection")
    void shouldRetrieveExpenseThroughRestApi()
            throws Exception {

        User user = registerUser(
                "API Expense Retrieval User"
        );

        Expense expense =
                createApiExpense(user);

        mockMvc.perform(
                        get(
                                API_EXPENSE_URL
                                        + "/"
                                        + expense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id")
                                .value(expense.getId())
                )

                .andExpect(
                        jsonPath("$.title")
                                .value(ORIGINAL_TITLE)
                )

                .andExpect(
                        jsonPath("$.amount").value(500.00)
                );

        mockMvc.perform(
                        get(API_EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalElements").value(1)
                )

                .andExpect(
                        jsonPath("$.content[0].id")
                                .value(expense.getId())
                )

                .andExpect(
                        jsonPath("$.filteredTotal").value(500.00)
                );

        assertExpenseCount(user, 1);
    }

    // ==========================================
    // TC-10: REST API EXPENSE UPDATE
    // ==========================================

    @Test
    @DisplayName("TC-10: REST API updates existing expense without duplication")
    void shouldUpdateExpenseThroughRestApi()
            throws Exception {

        User user = registerUser(
                "API Expense Update User"
        );

        Expense expense =
                createApiExpense(user);

        Long originalId =
                expense.getId();

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        mockMvc.perform(
                        put(
                                API_EXPENSE_URL
                                        + "/"
                                        + originalId
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(credentials.cookie())

                                .header(
                                        CSRF_HEADER,
                                        credentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(updatedExpenseJson())
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id").value(originalId)
                )

                .andExpect(
                        jsonPath("$.title")
                                .value(UPDATED_TITLE)
                )

                .andExpect(
                        jsonPath("$.amount").value(850.00)
                )

                .andExpect(
                        jsonPath("$.category").value("Travel")
                )

                .andExpect(
                        jsonPath("$.paymentMethod").value("Cash")
                );

        Expense storedExpense =
                findOwnedExpense(user, originalId);

        assertEquals(
                UPDATED_TITLE,
                storedExpense.getTitle()
        );

        assertMoney(
                "850.00",
                storedExpense.getAmount()
        );

        assertEquals(
                "Travel",
                storedExpense.getCategory()
        );

        assertEquals(
                "Cash",
                storedExpense.getPaymentMethod()
        );

        assertExpenseCount(user, 1);

        assertMoney(
                "850.00",
                expenseService.getTotalExpenses(user)
        );
    }

    // ==========================================
    // TC-11: REST API EXPENSE DELETION
    // ==========================================

    @Test
    @DisplayName("TC-11: REST API deletion removes financial record")
    void shouldDeleteExpenseThroughRestApi()
            throws Exception {

        User user = registerUser(
                "API Expense Delete User"
        );

        Expense expense =
                createApiExpense(user);

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        mockMvc.perform(
                        delete(
                                API_EXPENSE_URL
                                        + "/"
                                        + expense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(credentials.cookie())

                                .header(
                                        CSRF_HEADER,
                                        credentials.token()
                                )
                )

                .andExpect(status().isNoContent())

                .andExpect(content().string(""));

        assertFalse(
                expenseRepository.existsById(
                        expense.getId()
                )
        );

        assertExpenseCount(user, 0);

        mockMvc.perform(
                        get(
                                API_EXPENSE_URL
                                        + "/"
                                        + expense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isNotFound());

        assertMoney(
                "0.00",
                expenseService.getTotalExpenses(user)
        );
    }

    // ==========================================
    // TC-12: REST API VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-12: Invalid API expense request does not modify database")
    void shouldRejectInvalidApiExpenseRequest()
            throws Exception {

        User user = registerUser(
                "API Validation User"
        );

        Expense existingExpense =
                createApiExpense(user);

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        String invalidJson = """
                {
                    "title": "",
                    "amount": -500.00,
                    "category": "Food",
                    "date": "2098-03-15",
                    "paymentMethod": "UPI"
                }
                """;

        mockMvc.perform(
                        post(API_EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(credentials.cookie())

                                .header(
                                        CSRF_HEADER,
                                        credentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(invalidJson)
                )

                .andExpect(status().isBadRequest())

                .andExpect(
                        jsonPath("$.status").value(400)
                );

        assertExpenseCount(user, 1);

        // Invalid update must also preserve
        // the original financial record.

        CsrfCredentials updateCredentials =
                fetchCsrfCredentials(user);

        mockMvc.perform(
                        put(
                                API_EXPENSE_URL
                                        + "/"
                                        + existingExpense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(
                                        updateCredentials.cookie()
                                )

                                .header(
                                        CSRF_HEADER,
                                        updateCredentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(invalidJson)
                )

                .andExpect(status().isBadRequest())

                .andExpect(
                        jsonPath("$.status").value(400)
                );

        Expense storedExpense =
                findOwnedExpense(
                        user,
                        existingExpense.getId()
                );

        assertEquals(
                ORIGINAL_TITLE,
                storedExpense.getTitle()
        );

        assertMoney(
                "500.00",
                storedExpense.getAmount()
        );

        assertExpenseCount(user, 1);
    }

    // ==========================================
    // TC-13: WEB TO REST API INTEGRATION
    // ==========================================

    @Test
    @DisplayName("TC-13: Web-created expense is accessible through REST API")
    void shouldAccessWebCreatedExpenseThroughApi()
            throws Exception {

        User user = registerUser(
                "Web To API User"
        );

        MockHttpSession session =
                loginAndGetSession(user);

        Expense expense = createWebExpense(
                user,
                session,
                "Web Created Expense",
                "1250.75",
                "Shopping",
                "Credit Card"
        );

        mockMvc.perform(
                        get(
                                API_EXPENSE_URL
                                        + "/"
                                        + expense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id")
                                .value(expense.getId())
                )

                .andExpect(
                        jsonPath("$.title")
                                .value("Web Created Expense")
                )

                .andExpect(
                        jsonPath("$.amount").value(1250.75)
                )

                .andExpect(
                        jsonPath("$.category")
                                .value("Shopping")
                )

                .andExpect(
                        jsonPath("$.paymentMethod")
                                .value("Credit Card")
                );

        assertExpenseCount(user, 1);

        assertMoney(
                "1250.75",
                expenseService.getTotalExpenses(user)
        );
    }

    // ==========================================
    // TC-14: REST API TO WEB INTEGRATION
    // ==========================================

    @Test
    @DisplayName("TC-14: API-created expense is accessible and editable through web")
    void shouldAccessApiCreatedExpenseThroughWeb()
            throws Exception {

        User user = registerUser(
                "API To Web User"
        );

        Expense expense =
                createApiExpense(user);

        MockHttpSession session =
                loginAndGetSession(user);

        MvcResult result = mockMvc.perform(
                        get(
                                "/expenses/edit/"
                                        + expense.getId()
                        )

                                .session(session)
                )

                .andExpect(status().isOk())

                .andExpect(
                        model().attributeExists("expense")
                )

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                )

                .andReturn();

        assertNotNull(
                result.getModelAndView()
        );

        Expense modelExpense = assertInstanceOf(
                Expense.class,

                result.getModelAndView()
                        .getModel()
                        .get("expense")
        );

        assertEquals(
                expense.getId(),
                modelExpense.getId()
        );

        assertEquals(
                ORIGINAL_TITLE,
                modelExpense.getTitle()
        );

        assertMoney(
                "500.00",
                modelExpense.getAmount()
        );

        // Update the API-created expense
        // through the web application.

        mockMvc.perform(
                        post("/expenses/save")

                                .session(session)

                                .with(csrf())

                                .param(
                                        "id",
                                        expense.getId().toString()
                                )

                                .param(
                                        "title",
                                        "Web Updated API Expense"
                                )

                                .param("amount", "950.00")

                                .param("category", "Food")

                                .param("date", TEST_DATE)

                                .param("paymentMethod", "UPI")
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/"));

        // Verify the update through REST API.

        mockMvc.perform(
                        get(
                                API_EXPENSE_URL
                                        + "/"
                                        + expense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.title")
                                .value("Web Updated API Expense")
                )

                .andExpect(
                        jsonPath("$.amount").value(950.00)
                );

        assertExpenseCount(user, 1);

        assertMoney(
                "950.00",
                expenseService.getTotalExpenses(user)
        );
    }

    // ==========================================
    // TC-15: MULTI-USER EXPENSE ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-15: Separate users cannot access or modify each other's expenses")
    void shouldMaintainExpenseIsolationBetweenUsers()
            throws Exception {

        User firstUser = registerUser(
                "First Expense Owner"
        );

        User secondUser = registerUser(
                "Second Expense Owner"
        );

        MockHttpSession firstSession =
                loginAndGetSession(firstUser);

        MockHttpSession secondSession =
                loginAndGetSession(secondUser);

        Expense firstExpense = createWebExpense(
                firstUser,
                firstSession,
                "First User Private Expense",
                "1500.00",
                "Food",
                "UPI"
        );

        Expense secondExpense = createWebExpense(
                secondUser,
                secondSession,
                "Second User Private Expense",
                "2500.00",
                "Travel",
                "Cash"
        );

        assertExpenseCount(firstUser, 1);

        assertExpenseCount(secondUser, 1);

        // Second user cannot open first user's
        // expense editing page.

        mockMvc.perform(
                        get(
                                "/expenses/edit/"
                                        + firstExpense.getId()
                        )

                                .session(secondSession)
                )

                .andExpect(status().isNotFound());

        // Second user cannot delete first user's
        // expense through the web application.

        mockMvc.perform(
                        post(
                                "/expenses/delete/"
                                        + firstExpense.getId()
                        )

                                .session(secondSession)

                                .with(csrf())
                )

                .andExpect(status().isNotFound());

        // Second user cannot read first user's
        // private expense through REST API.

        mockMvc.perform(
                        get(
                                API_EXPENSE_URL
                                        + "/"
                                        + firstExpense.getId()
                        )

                                .with(
                                        httpBasic(
                                                secondUser.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isNotFound());

        // Second user cannot update first user's
        // expense even with valid CSRF credentials.

        CsrfCredentials updateCredentials =
                fetchCsrfCredentials(secondUser);

        mockMvc.perform(
                        put(
                                API_EXPENSE_URL
                                        + "/"
                                        + firstExpense.getId()
                        )

                                .with(
                                        httpBasic(
                                                secondUser.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(
                                        updateCredentials.cookie()
                                )

                                .header(
                                        CSRF_HEADER,
                                        updateCredentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(updatedExpenseJson())
                )

                .andExpect(status().isNotFound());

        // Second user cannot delete first user's
        // expense through REST API.

        CsrfCredentials deleteCredentials =
                fetchCsrfCredentials(secondUser);

        mockMvc.perform(
                        delete(
                                API_EXPENSE_URL
                                        + "/"
                                        + firstExpense.getId()
                        )

                                .with(
                                        httpBasic(
                                                secondUser.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(
                                        deleteCredentials.cookie()
                                )

                                .header(
                                        CSRF_HEADER,
                                        deleteCredentials.token()
                                )
                )

                .andExpect(status().isNotFound());

        // Second user's collection must contain
        // only the second user's own expense.

        mockMvc.perform(
                        get(API_EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                secondUser.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.totalElements").value(1)
                )

                .andExpect(
                        jsonPath("$.content[0].id")
                                .value(secondExpense.getId())
                )

                .andExpect(
                        jsonPath("$.filteredTotal").value(2500.00)
                );

        // Verify both users' records remain intact.

        Expense firstStoredExpense =
                findOwnedExpense(
                        firstUser,
                        firstExpense.getId()
                );

        Expense secondStoredExpense =
                findOwnedExpense(
                        secondUser,
                        secondExpense.getId()
                );

        assertEquals(
                "First User Private Expense",
                firstStoredExpense.getTitle()
        );

        assertEquals(
                "Second User Private Expense",
                secondStoredExpense.getTitle()
        );

        assertMoney(
                "1500.00",
                firstStoredExpense.getAmount()
        );

        assertMoney(
                "2500.00",
                secondStoredExpense.getAmount()
        );

        assertMoney(
                "1500.00",
                expenseService.getTotalExpenses(firstUser)
        );

        assertMoney(
                "2500.00",
                expenseService.getTotalExpenses(secondUser)
        );

        assertExpenseCount(firstUser, 1);

        assertExpenseCount(secondUser, 1);
    }

    // ==========================================
    // HELPER: REGISTER REAL USER
    // ==========================================

    private User registerUser(String name)
            throws Exception {

        String email =
                "expense-integration-"
                        + UUID.randomUUID()
                        + "@fintrack.example";

        // Track email before registration
        // so cleanup can run after failures.

        testEmails.add(email);

        mockMvc.perform(
                        post("/register")

                                .param("name", name)

                                .param("email", email)

                                .param(
                                        "password",
                                        TEST_PASSWORD
                                )

                                .param(
                                        "confirmPassword",
                                        TEST_PASSWORD
                                )

                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(
                        redirectedUrl("/login?registered")
                );

        User user = userRepository
                .findByEmail(email)
                .orElseThrow(
                        () -> new AssertionError(
                                "Registered user not found"
                        )
                );

        assertNotNull(user.getId());

        assertEquals(
                "ROLE_USER",
                user.getRole()
        );

        return user;
    }

    // ==========================================
    // HELPER: LOGIN AND GET SESSION
    // ==========================================

    private MockHttpSession loginAndGetSession(
            User user
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        post("/login")

                                .param(
                                        "email",
                                        user.getEmail()
                                )

                                .param(
                                        "password",
                                        TEST_PASSWORD
                                )

                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/"))

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                                .withRoles("USER")
                )

                .andReturn();

        MockHttpSession session =
                (MockHttpSession) result
                        .getRequest()
                        .getSession(false);

        assertNotNull(
                session,
                "Successful login must create a session"
        );

        assertFalse(session.isInvalid());

        return session;
    }

    // ==========================================
    // HELPER: PERFORM WEB EXPENSE SAVE
    // ==========================================

    private ResultActions performWebExpenseSave(
            MockHttpSession session,
            String title,
            String amount,
            String category,
            String paymentMethod
    ) throws Exception {

        return mockMvc.perform(
                post("/expenses/save")

                        .session(session)

                        .with(csrf())

                        .param("title", title)

                        .param("amount", amount)

                        .param("category", category)

                        .param("date", TEST_DATE)

                        .param(
                                "paymentMethod",
                                paymentMethod
                        )
        );
    }

    // ==========================================
    // HELPER: CREATE EXPENSE THROUGH WEB
    // ==========================================

    private Expense createWebExpense(
            User user,
            MockHttpSession session,
            String title,
            String amount,
            String category,
            String paymentMethod
    ) throws Exception {

        long previousCount =
                expenseRepository.countByUserId(
                        user.getId()
                );

        performWebExpenseSave(
                session,
                title,
                amount,
                category,
                paymentMethod
        )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/"));

        assertExpenseCount(
                user,
                previousCount + 1
        );

        Expense expense =
                expenseRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        )

                        .stream()

                        .filter(
                                item -> title.equals(
                                        item.getTitle()
                                )
                        )

                        .findFirst()

                        .orElseThrow(
                                () -> new AssertionError(
                                        "Web-created expense not found"
                                )
                        );

        assertNotNull(expense.getId());

        assertMoney(
                amount,
                expense.getAmount()
        );

        return expense;
    }

    // ==========================================
    // HELPER: CREATE EXPENSE THROUGH REST API
    // ==========================================

    private Expense createApiExpense(User user)
            throws Exception {

        long previousCount =
                expenseRepository.countByUserId(
                        user.getId()
                );

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        MvcResult result = mockMvc.perform(
                        post(API_EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(credentials.cookie())

                                .header(
                                        CSRF_HEADER,
                                        credentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )

                .andExpect(status().isCreated())

                .andExpect(
                        jsonPath("$.id").isNumber()
                )

                .andExpect(
                        jsonPath("$.title")
                                .value(ORIGINAL_TITLE)
                )

                .andReturn();

        assertExpenseCount(
                user,
                previousCount + 1
        );

        String location =
                result.getResponse()
                        .getHeader("Location");

        assertNotNull(location);

        assertTrue(
                location.startsWith(
                        API_EXPENSE_URL + "/"
                )
        );

        Long expenseId = Long.valueOf(
                location.substring(
                        (API_EXPENSE_URL + "/").length()
                )
        );

        Expense expense =
                findOwnedExpense(user, expenseId);

        assertMoney(
                "500.00",
                expense.getAmount()
        );

        return expense;
    }

    // ==========================================
    // HELPER: FETCH REAL CSRF CREDENTIALS
    // ==========================================

    private CsrfCredentials fetchCsrfCredentials(
            User user
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        get(API_CSRF_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.headerName")
                                .value(CSRF_HEADER)
                )

                .andExpect(
                        jsonPath("$.token").isString()
                )

                .andExpect(
                        jsonPath("$.token").isNotEmpty()
                )

                .andReturn();

        Cookie effectiveCookie = null;

        // Process all response cookies in order.
        // Authentication may clear and replace
        // an existing CSRF token.

        for (Cookie responseCookie :
                result.getResponse().getCookies()) {

            if (!CSRF_COOKIE.equals(
                    responseCookie.getName()
            )) {
                continue;
            }

            String value =
                    responseCookie.getValue();

            boolean deletionCookie =
                    responseCookie.getMaxAge() == 0
                            || value == null
                            || value.isBlank();

            if (deletionCookie) {

                effectiveCookie = null;

            } else {

                effectiveCookie = responseCookie;
            }
        }

        assertNotNull(
                effectiveCookie,
                "CSRF endpoint must issue a usable cookie"
        );

        String token =
                effectiveCookie.getValue();

        assertNotNull(token);

        assertFalse(token.isBlank());

        jsonPath("$.token")
                .value(token)
                .match(result);

        assertNull(
                result.getRequest().getSession(false)
        );

        return new CsrfCredentials(
                effectiveCookie,
                token
        );
    }

    // ==========================================
    // HELPER: FIND OWNED EXPENSE
    // ==========================================

    private Expense findOwnedExpense(
            User user,
            Long expenseId
    ) {

        return expenseRepository
                .findByIdAndUserId(
                        expenseId,
                        user.getId()
                )

                .orElseThrow(
                        () -> new AssertionError(
                                "Owned expense not found: "
                                        + expenseId
                        )
                );
    }

    // ==========================================
    // HELPER: VERIFY EXPENSE COUNT
    // ==========================================

    private void assertExpenseCount(
            User user,
            long expectedCount
    ) {

        assertEquals(
                expectedCount,

                expenseRepository.countByUserId(
                        user.getId()
                ),

                "Unexpected number of expenses for user"
        );
    }

    // ==========================================
    // HELPER: VERIFY MONEY VALUES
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

                "Unexpected financial amount"
        );
    }

    // ==========================================
    // HELPER: ORIGINAL EXPENSE JSON
    // ==========================================

    private String originalExpenseJson() {

        return """
                {
                    "title": "Integration Grocery Expense",
                    "amount": 500.00,
                    "category": "Food",
                    "date": "2098-03-15",
                    "paymentMethod": "UPI"
                }
                """;
    }

    // ==========================================
    // HELPER: UPDATED EXPENSE JSON
    // ==========================================

    private String updatedExpenseJson() {

        return """
                {
                    "title": "Updated Travel Expense",
                    "amount": 850.00,
                    "category": "Travel",
                    "date": "2098-03-15",
                    "paymentMethod": "Cash"
                }
                """;
    }

    // ==========================================
    // HELPER: DATABASE SAFETY CHECK
    // ==========================================

    private void verifyIsolatedTestDatabase()
            throws SQLException {

        try (
                Connection connection =
                        dataSource.getConnection()
        ) {

            String databaseUrl =
                    connection.getMetaData()
                            .getURL();

            assertNotNull(databaseUrl);

            assertTrue(
                    databaseUrl.startsWith(
                            "jdbc:h2:mem:fintrack_expense_integration_test"
                    ),

                    "Unsafe database configuration: "
                            + databaseUrl
            );
        }
    }

    // ==========================================
    // INTERNAL CSRF CREDENTIALS RECORD
    // ==========================================

    private record CsrfCredentials(
            Cookie cookie,
            String token
    ) {
    }
}