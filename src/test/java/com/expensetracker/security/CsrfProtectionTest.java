package com.expensetracker.security;

import com.expensetracker.entity.User;
import com.expensetracker.entity.Expense;

import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.ExpenseRepository;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.http.MediaType;

import org.springframework.security.crypto.password.PasswordEncoder;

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

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:fintrack_csrf_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
@DisplayName("FinTrack CSRF Protection Integration Tests")
class CsrfProtectionTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DataSource dataSource;

    private MockMvc mockMvc;

    private User testUser;

    private static final String BASE_URL = "/api/v1";

    private static final String EXPENSE_URL =
            BASE_URL + "/expenses";

    private static final String CSRF_URL =
            BASE_URL + "/csrf";

    private static final String CSRF_COOKIE =
            "XSRF-TOKEN";

    private static final String CSRF_HEADER =
            "X-XSRF-TOKEN";

    private static final String TEST_PASSWORD =
            "FinTrack@CsrfSecurity123";

    private static final String TEST_USER_NAME =
            "FinTrack CSRF Security User";

    private static final String TEST_DATE =
            "2098-01-15";

    private static final String ORIGINAL_TITLE =
            "CSRF Test Expense";

    private static final String UPDATED_TITLE =
            "Updated CSRF Test Expense";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws SQLException {

        testUser = null;

        verifyIsolatedTestDatabase();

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

        if (testUser == null || testUser.getId() == null) {
            return;
        }

        verifyIsolatedTestDatabase();

        expenseRepository.deleteAll(
                expenseRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                testUser.getId()
                        )
        );

        expenseRepository.flush();

        userRepository.deleteById(testUser.getId());

        userRepository.flush();
    }

    // ==========================================
    // TC-01: ANONYMOUS CSRF TOKEN REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-01: Reject anonymous CSRF token request")
    void shouldRejectAnonymousCsrfTokenRequest()
            throws Exception {

        mockMvc.perform(get(CSRF_URL))

                .andExpect(status().isUnauthorized())

                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )

                .andExpect(
                        jsonPath("$.status").value(401)
                )

                .andExpect(
                        jsonPath("$.error")
                                .value("Unauthorized")
                )

                .andExpect(
                        jsonPath("$.message")
                                .value("Authentication is required")
                )

                .andExpect(
                        jsonPath("$.token").doesNotExist()
                )

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-02: AUTHENTICATED TOKEN GENERATION
    // ==========================================

    @Test
    @DisplayName("TC-02: Generate CSRF token for authenticated API user")
    void shouldGenerateAuthenticatedCsrfToken()
            throws Exception {

        User user = createTestUser();

        MvcResult result = mockMvc.perform(
                        get(CSRF_URL)
                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )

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

                .andExpect(
                        cookie().exists(CSRF_COOKIE)
                )

                .andReturn();

        assertNull(
                result.getRequest().getSession(false),
                "API CSRF generation should remain stateless"
        );

        assertNull(
                result.getResponse().getCookie("JSESSIONID")
        );
    }

    // ==========================================
    // TC-03: COOKIE AND TOKEN MATCHING
    // CORRECTED IMPLEMENTATION
    // ==========================================

    @Test
    @DisplayName("TC-03: Verify effective CSRF cookie and token after authentication")
    void shouldMatchCsrfCookieAndResponseToken()
            throws Exception {

        User user = createTestUser();

        CsrfCredentials firstToken =
                fetchCsrfCredentials(user);

        assertNotNull(firstToken.cookie());

        assertEquals(
                CSRF_COOKIE,
                firstToken.cookie().getName()
        );

        assertFalse(
                firstToken.cookie().getValue().isBlank()
        );

        assertEquals(
                firstToken.token(),
                firstToken.cookie().getValue()
        );

        assertEquals(
                "/",
                firstToken.cookie().getPath()
        );

        assertFalse(
                firstToken.cookie().isHttpOnly()
        );

        // A request without an existing cookie
        // should generate a fresh token.

        CsrfCredentials secondToken =
                fetchCsrfCredentials(user);

        assertNotEquals(
                firstToken.token(),
                secondToken.token()
        );

        // Send the existing cookie again.
        // Authentication may clear and rotate it.

        MvcResult result = mockMvc.perform(
                        get(CSRF_URL)

                                .cookie(firstToken.cookie())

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

        // Process all response cookies in order.
        // This handles both deletion and replacement.

        Cookie effectiveCookie =
                resolveEffectiveCsrfCookie(
                        result,
                        firstToken.cookie()
                );

        assertNotNull(
                effectiveCookie,
                "A usable CSRF cookie must remain after authentication"
        );

        assertEquals(
                CSRF_COOKIE,
                effectiveCookie.getName()
        );

        String effectiveToken =
                effectiveCookie.getValue();

        assertNotNull(effectiveToken);

        assertFalse(
                effectiveToken.isBlank(),
                "Effective CSRF cookie must not be empty"
        );

        assertFalse(
                effectiveCookie.isHttpOnly()
        );

        // Verify the effective cookie matches
        // the token returned by the API.

        jsonPath("$.token")
                .value(effectiveToken)
                .match(result);

        // Verify the effective token works
        // for an actual protected operation.

        mockMvc.perform(
                        post(EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(effectiveCookie)

                                .header(
                                        CSRF_HEADER,
                                        effectiveToken
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )

                .andExpect(status().isCreated())

                .andExpect(
                        jsonPath("$.title")
                                .value(ORIGINAL_TITLE)
                );

        assertExpenseCount(user, 1);
    }

    // ==========================================
    // TC-04: POST WITHOUT CSRF TOKEN
    // ==========================================

    @Test
    @DisplayName("TC-04: Reject expense creation without CSRF token")
    void shouldRejectPostWithoutCsrfToken()
            throws Exception {

        User user = createTestUser();

        assertExpenseCount(user, 0);

        assertForbidden(
                mockMvc.perform(
                        post(EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )
        );

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-05: PUT WITHOUT CSRF TOKEN
    // ==========================================

    @Test
    @DisplayName("TC-05: Reject expense update without CSRF token")
    void shouldRejectPutWithoutCsrfToken()
            throws Exception {

        User user = createTestUser();

        Expense expense = createTestExpense(user);

        assertForbidden(
                mockMvc.perform(
                        put(
                                EXPENSE_URL + "/" + expense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(updatedExpenseJson())
                )
        );

        Expense storedExpense = expenseRepository

                .findByIdAndUserId(
                        expense.getId(),
                        user.getId()
                )

                .orElseThrow();

        assertEquals(
                ORIGINAL_TITLE,
                storedExpense.getTitle()
        );

        assertEquals(
                0,
                new BigDecimal("500.00")
                        .compareTo(storedExpense.getAmount())
        );

        assertExpenseCount(user, 1);
    }

    // ==========================================
    // TC-06: DELETE WITHOUT CSRF TOKEN
    // ==========================================

    @Test
    @DisplayName("TC-06: Reject expense deletion without CSRF token")
    void shouldRejectDeleteWithoutCsrfToken()
            throws Exception {

        User user = createTestUser();

        Expense expense = createTestExpense(user);

        assertForbidden(
                mockMvc.perform(
                        delete(
                                EXPENSE_URL + "/" + expense.getId()
                        )

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )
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
    // TC-07: INVALID CSRF TOKEN
    // ==========================================

    @Test
    @DisplayName("TC-07: Reject mismatched CSRF cookie and header")
    void shouldRejectInvalidCsrfToken()
            throws Exception {

        User user = createTestUser();

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        assertForbidden(
                mockMvc.perform(
                        post(EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(credentials.cookie())

                                .header(
                                        CSRF_HEADER,
                                        "invalid-csrf-token"
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )
        );

        assertExpenseCount(user, 0);

        Cookie wrongCookie = new Cookie(
                CSRF_COOKIE,
                UUID.randomUUID().toString()
        );

        assertForbidden(
                mockMvc.perform(
                        post(EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(wrongCookie)

                                .header(
                                        CSRF_HEADER,
                                        credentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )
        );

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-08: CSRF COOKIE ONLY
    // ==========================================

    @Test
    @DisplayName("TC-08: Reject CSRF cookie without matching header")
    void shouldRejectCsrfCookieOnly()
            throws Exception {

        User user = createTestUser();

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        assertForbidden(
                mockMvc.perform(
                        post(EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .cookie(credentials.cookie())

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )
        );

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-09: CSRF HEADER ONLY
    // ==========================================

    @Test
    @DisplayName("TC-09: Reject CSRF header without matching cookie")
    void shouldRejectCsrfHeaderOnly()
            throws Exception {

        User user = createTestUser();

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        assertForbidden(
                mockMvc.perform(
                        post(EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )

                                .header(
                                        CSRF_HEADER,
                                        credentials.token()
                                )

                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )

                                .content(originalExpenseJson())
                )
        );

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-10: VALID CSRF POST
    // ==========================================

    @Test
    @DisplayName("TC-10: Create expense using valid CSRF cookie and header")
    void shouldAllowPostWithValidCsrfToken()
            throws Exception {

        User user = createTestUser();

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        MvcResult result = mockMvc.perform(
                        post(EXPENSE_URL)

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
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )

                .andExpect(
                        jsonPath("$.id").isNumber()
                )

                .andExpect(
                        jsonPath("$.title").value(ORIGINAL_TITLE)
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

        Expense savedExpense = expenseRepository

                .findByUserIdOrderByDateDescIdDesc(
                        user.getId()
                )

                .get(0);

        assertEquals(
                ORIGINAL_TITLE,
                savedExpense.getTitle()
        );

        assertEquals(
                EXPENSE_URL + "/" + savedExpense.getId(),
                result.getResponse().getHeader("Location")
        );

        assertNull(
                result.getRequest().getSession(false)
        );
    }

    // ==========================================
    // TC-11: VALID CSRF PUT
    // ==========================================

    @Test
    @DisplayName("TC-11: Update expense using valid CSRF cookie and header")
    void shouldAllowPutWithValidCsrfToken()
            throws Exception {

        User user = createTestUser();

        Expense expense = createTestExpense(user);

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        mockMvc.perform(
                        put(
                                EXPENSE_URL + "/" + expense.getId()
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
                        jsonPath("$.id").value(expense.getId())
                )

                .andExpect(
                        jsonPath("$.title").value(UPDATED_TITLE)
                )

                .andExpect(
                        jsonPath("$.amount").value(750.00)
                )

                .andExpect(
                        jsonPath("$.category").value("Travel")
                )

                .andExpect(
                        jsonPath("$.paymentMethod").value("Cash")
                );

        Expense updatedExpense = expenseRepository

                .findByIdAndUserId(
                        expense.getId(),
                        user.getId()
                )

                .orElseThrow();

        assertEquals(
                UPDATED_TITLE,
                updatedExpense.getTitle()
        );

        assertEquals(
                0,
                new BigDecimal("750.00")
                        .compareTo(updatedExpense.getAmount())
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
    // TC-12: VALID CSRF DELETE
    // ==========================================

    @Test
    @DisplayName("TC-12: Delete expense using valid CSRF cookie and header")
    void shouldAllowDeleteWithValidCsrfToken()
            throws Exception {

        User user = createTestUser();

        Expense expense = createTestExpense(user);

        CsrfCredentials credentials =
                fetchCsrfCredentials(user);

        assertExpenseCount(user, 1);

        mockMvc.perform(
                        delete(
                                EXPENSE_URL + "/" + expense.getId()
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
                expenseRepository
                        .findByIdAndUserId(
                                expense.getId(),
                                user.getId()
                        )
                        .isPresent()
        );

        assertExpenseCount(user, 0);
    }

    // ==========================================
    // TC-13: WEB LOGIN WITHOUT CSRF
    // ==========================================

    @Test
    @DisplayName("TC-13: Reject web login without CSRF token")
    void shouldRejectWebLoginWithoutCsrf()
            throws Exception {

        User user = createTestUser();

        mockMvc.perform(
                        post("/login")

                                .param(
                                        "email",
                                        user.getEmail()
                                )

                                .param(
                                        "password",
                                        TEST_PASSWORD
                                )
                )

                .andExpect(status().isForbidden())

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-14: WEB LOGIN WITH INVALID CSRF
    // ==========================================

    @Test
    @DisplayName("TC-14: Reject web login with invalid CSRF token")
    void shouldRejectWebLoginWithInvalidCsrf()
            throws Exception {

        User user = createTestUser();

        mockMvc.perform(
                        post("/login")

                                .param(
                                        "email",
                                        user.getEmail()
                                )

                                .param(
                                        "password",
                                        TEST_PASSWORD
                                )

                                .with(csrf().useInvalidToken())
                )

                .andExpect(status().isForbidden())

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-15: WEB LOGIN WITH VALID CSRF
    // ==========================================

    @Test
    @DisplayName("TC-15: Allow web login with valid CSRF token")
    void shouldAllowWebLoginWithValidCsrf()
            throws Exception {

        User user = createTestUser();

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

        assertNotNull(
                result.getRequest().getSession(false),
                "Successful web login must create a session"
        );
    }

    // ==========================================
    // NEW HELPER: RESOLVE EFFECTIVE CSRF COOKIE
    // ==========================================

    private Cookie resolveEffectiveCsrfCookie(
            MvcResult result,
            Cookie existingCookie
    ) {

        Cookie effectiveCookie = existingCookie;

        // Process cookies in response order,
        // similar to a browser cookie store.

        for (Cookie responseCookie :
                result.getResponse().getCookies()) {

            if (!CSRF_COOKIE.equals(
                    responseCookie.getName()
            )) {
                continue;
            }

            String value = responseCookie.getValue();

            boolean deletionCookie =
                    responseCookie.getMaxAge() == 0
                            || value == null
                            || value.isBlank();

            if (deletionCookie) {

                // Remove the old CSRF cookie.

                effectiveCookie = null;

            } else {

                // Retain the latest valid replacement.

                effectiveCookie = responseCookie;
            }
        }

        return effectiveCookie;
    }

    // ==========================================
    // HELPER: FETCH ACTUAL API CSRF TOKEN
    // ==========================================

    private CsrfCredentials fetchCsrfCredentials(
            User user
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        get(CSRF_URL)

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
                        jsonPath("$.token").isNotEmpty()
                )

                .andExpect(
                        cookie().exists(CSRF_COOKIE)
                )

                .andReturn();

        Cookie tokenCookie =
                resolveEffectiveCsrfCookie(result, null);

        assertNotNull(
                tokenCookie,
                "CSRF endpoint must issue a usable token cookie"
        );

        String token = tokenCookie.getValue();

        assertNotNull(token);

        assertFalse(token.isBlank());

        jsonPath("$.token")
                .value(token)
                .match(result);

        return new CsrfCredentials(
                tokenCookie,
                token
        );
    }

    // ==========================================
    // HELPER: ASSERT API CSRF ERROR
    // ==========================================

    private ResultActions assertForbidden(
            ResultActions resultActions
    ) throws Exception {

        return resultActions

                .andExpect(status().isForbidden())

                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )

                .andExpect(
                        jsonPath("$.status").value(403)
                )

                .andExpect(
                        jsonPath("$.error").value("Forbidden")
                )

                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Access denied or invalid CSRF token"
                                )
                )

                .andExpect(
                        jsonPath("$.stackTrace").doesNotExist()
                )

                .andExpect(
                        jsonPath("$.exception").doesNotExist()
                )

                .andExpect(
                        header().doesNotExist("Location")
                );
    }

    // ==========================================
    // HELPER: CREATE TEMPORARY TEST USER
    // ==========================================

    private User createTestUser() {

        User user = new User();

        user.setName(TEST_USER_NAME);

        user.setEmail(
                "csrf-security-"
                        + UUID.randomUUID()
                        + "@fintrack.example"
        );

        user.setPassword(
                passwordEncoder.encode(TEST_PASSWORD)
        );

        user.setRole("ROLE_USER");

        testUser = userRepository.saveAndFlush(user);

        assertNotNull(testUser.getId());

        return testUser;
    }

    // ==========================================
    // HELPER: CREATE TEST EXPENSE
    // ==========================================

    private Expense createTestExpense(User user) {

        Expense expense = new Expense();

        expense.setTitle(ORIGINAL_TITLE);

        expense.setAmount(
                new BigDecimal("500.00")
        );

        expense.setCategory("Food");

        expense.setDate(
                LocalDate.parse(TEST_DATE)
        );

        expense.setPaymentMethod("UPI");

        expense.setUser(user);

        Expense savedExpense =
                expenseRepository.saveAndFlush(expense);

        assertNotNull(savedExpense.getId());

        return savedExpense;
    }

    // ==========================================
    // HELPER: VERIFY USER EXPENSE COUNT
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
                "Unexpected number of stored expenses"
        );
    }

    // ==========================================
    // HELPER: ORIGINAL EXPENSE JSON
    // ==========================================

    private String originalExpenseJson() {

        return """
                {
                    "title": "CSRF Test Expense",
                    "amount": 500.00,
                    "category": "Food",
                    "date": "2098-01-15",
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
                    "title": "Updated CSRF Test Expense",
                    "amount": 750.00,
                    "category": "Travel",
                    "date": "2098-01-15",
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
                    connection.getMetaData().getURL();

            assertNotNull(databaseUrl);

            assertTrue(
                    databaseUrl.startsWith(
                            "jdbc:h2:mem:fintrack_csrf_test"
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