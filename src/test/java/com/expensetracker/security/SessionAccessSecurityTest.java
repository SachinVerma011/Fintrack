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
import org.springframework.mock.web.MockHttpSession;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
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
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:fintrack_session_security_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
@DisplayName("FinTrack Session and Access Security Tests")
class SessionAccessSecurityTest {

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

    private final List<User> testUsers = new ArrayList<>();

    private static final String TEST_PASSWORD =
            "FinTrack@SessionSecurity123";

    private static final String LOGIN_URL = "/login";

    private static final String LOGOUT_URL = "/logout";

    private static final String DASHBOARD_URL = "/";

    private static final String API_EXPENSE_URL =
            "/api/v1/expenses";

    private static final String SECURITY_CONTEXT_KEY =
            HttpSessionSecurityContextRepository
                    .SPRING_SECURITY_CONTEXT_KEY;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws SQLException {

        testUsers.clear();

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

        verifyIsolatedTestDatabase();

        for (User user : testUsers) {

            if (user.getId() == null) {
                continue;
            }

            expenseRepository.deleteAll(
                    expenseRepository
                            .findByUserIdOrderByDateDescIdDesc(
                                    user.getId()
                            )
            );

            expenseRepository.flush();

            userRepository.deleteById(user.getId());

            userRepository.flush();
        }

        testUsers.clear();
    }

    // ==========================================
    // TC-01: SUCCESSFUL LOGIN CREATES SESSION
    // ==========================================

    @Test
    @DisplayName("TC-01: Successful web login creates authenticated session")
    void shouldCreateSessionAfterSuccessfulLogin()
            throws Exception {

        User user = createTestUser("Session Test User");

        MockHttpSession session =
                loginAndGetSession(user);

        assertNotNull(session);

        assertFalse(session.isInvalid());

        assertNotNull(session.getId());

        assertSessionPrincipal(
                session,
                user.getEmail()
        );
    }

    // ==========================================
    // TC-02: INVALID LOGIN
    // ==========================================

    @Test
    @DisplayName("TC-02: Invalid credentials must not create authenticated session")
    void shouldNotAuthenticateSessionWithInvalidCredentials()
            throws Exception {

        User user = createTestUser("Invalid Login User");

        MvcResult result = mockMvc.perform(
                        post(LOGIN_URL)
                                .param("email", user.getEmail())
                                .param("password", "IncorrectPassword123")
                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/login?error"))

                .andExpect(unauthenticated())

                .andReturn();

        MockHttpSession session =
                (MockHttpSession) result
                        .getRequest()
                        .getSession(false);

        if (session != null) {

            Object context =
                    session.getAttribute(SECURITY_CONTEXT_KEY);

            if (context instanceof SecurityContext securityContext) {

                assertNull(
                        securityContext.getAuthentication()
                );

            } else {

                assertNull(context);
            }
        }
    }

    // ==========================================
    // TC-03: SESSION REUSE
    // ==========================================

    @Test
    @DisplayName("TC-03: Authenticated session can access dashboard")
    void shouldAllowDashboardAccessWithAuthenticatedSession()
            throws Exception {

        User user = createTestUser("Dashboard Session User");

        MockHttpSession session =
                loginAndGetSession(user);

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(session)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                                .withRoles("USER")
                );

        assertSessionPrincipal(
                session,
                user.getEmail()
        );
    }

    // ==========================================
    // TC-04: ANONYMOUS ACCESS
    // CORRECTED REDIRECT ASSERTION
    // ==========================================

    @Test
    @DisplayName("TC-04: Anonymous dashboard request redirects to login")
    void shouldRejectAnonymousDashboardAccess()
            throws Exception {

        mockMvc.perform(get(DASHBOARD_URL))

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl(LOGIN_URL))

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-05: SESSION FIXATION PROTECTION
    // CORRECTED SESSION SIMULATION
    // ==========================================

    @Test
    @DisplayName("TC-05: Successful authentication rotates existing session ID")
    void shouldRotateSessionIdAfterAuthentication()
            throws Exception {

        User user = createTestUser("Session Fixation User");

        // First access a protected resource anonymously.
        // Spring Security should create a session
        // to save the original request.

        MvcResult anonymousResult = mockMvc.perform(
                        get(DASHBOARD_URL)
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl(LOGIN_URL))

                .andExpect(unauthenticated())

                .andReturn();

        MockHttpSession existingSession =
                (MockHttpSession) anonymousResult
                        .getRequest()
                        .getSession(false);

        assertNotNull(
                existingSession,
                "Anonymous protected request should create a saved-request session"
        );

        assertFalse(existingSession.isInvalid());

        String originalSessionId =
                existingSession.getId();

        assertNotNull(originalSessionId);

        existingSession.setAttribute(
                "fintrack-test-marker",
                "before-authentication"
        );

        // Simulate a browser returning a valid
        // pre-authentication session identifier.

        MvcResult result = mockMvc.perform(
                        post(LOGIN_URL)

                                .session(existingSession)

                                .cookie(
                                        new Cookie(
                                                "JSESSIONID",
                                                originalSessionId
                                        )
                                )

                                .param("email", user.getEmail())

                                .param("password", TEST_PASSWORD)

                                .with(csrf())

                                .with(request -> {

                                    request.setRequestedSessionId(
                                            originalSessionId
                                    );

                                    request.setRequestedSessionIdValid(
                                            true
                                    );

                                    request.setRequestedSessionIdFromCookie(
                                            true
                                    );

                                    return request;
                                })
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl(DASHBOARD_URL))

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                                .withRoles("USER")
                )

                .andReturn();

        MockHttpSession authenticatedSession =
                (MockHttpSession) result
                        .getRequest()
                        .getSession(false);

        assertNotNull(authenticatedSession);

        assertFalse(authenticatedSession.isInvalid());

        // Do not remove or weaken this assertion.
        // Authentication must rotate the session ID.

        assertNotEquals(
                originalSessionId,
                authenticatedSession.getId(),
                "Session ID must change after authentication"
        );

        assertSessionPrincipal(
                authenticatedSession,
                user.getEmail()
        );

        // Verify the authenticated session is usable.

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(authenticatedSession)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                );
    }

    // ==========================================
    // TC-06: LOGOUT INVALIDATES SESSION
    // ==========================================

    @Test
    @DisplayName("TC-06: Successful logout invalidates authenticated session")
    void shouldInvalidateSessionAfterLogout()
            throws Exception {

        User user = createTestUser("Logout Session User");

        MockHttpSession session =
                loginAndGetSession(user);

        assertFalse(session.isInvalid());

        mockMvc.perform(
                        post(LOGOUT_URL)
                                .session(session)
                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/login?logout"))

                .andExpect(unauthenticated());

        assertTrue(
                session.isInvalid(),
                "Logout must invalidate the authenticated session"
        );
    }

    // ==========================================
    // TC-07: LOGOUT CLEARS AUTHENTICATION
    // ==========================================

    @Test
    @DisplayName("TC-07: Logout clears authentication and expires session cookie")
    void shouldClearAuthenticationAndSessionCookie()
            throws Exception {

        User user = createTestUser("Logout Cookie User");

        MockHttpSession session =
                loginAndGetSession(user);

        MvcResult result = mockMvc.perform(
                        post(LOGOUT_URL)
                                .session(session)
                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/login?logout"))

                .andExpect(unauthenticated())

                .andExpect(cookie().exists("JSESSIONID"))

                .andExpect(cookie().maxAge("JSESSIONID", 0))

                .andReturn();

        assertTrue(session.isInvalid());

        assertNull(
                result.getRequest().getSession(false)
        );
    }

    // ==========================================
    // TC-08: LOGOUT WITHOUT CSRF
    // ==========================================

    @Test
    @DisplayName("TC-08: Logout without CSRF token is rejected")
    void shouldRejectLogoutWithoutCsrfToken()
            throws Exception {

        User user = createTestUser("Logout CSRF User");

        MockHttpSession session =
                loginAndGetSession(user);

        mockMvc.perform(
                        post(LOGOUT_URL)
                                .session(session)
                )

                .andExpect(status().isForbidden());

        assertFalse(
                session.isInvalid(),
                "Rejected logout must not invalidate session"
        );

        assertSessionPrincipal(
                session,
                user.getEmail()
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(session)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                );
    }

    // ==========================================
    // TC-09: INVALIDATED SESSION ACCESS
    // CORRECTED REDIRECT ASSERTION
    // ==========================================

    @Test
    @DisplayName("TC-09: Old session identifier cannot restore access after logout")
    void shouldRejectAccessAfterSessionInvalidation()
            throws Exception {

        User user = createTestUser("Expired Session User");

        MockHttpSession session =
                loginAndGetSession(user);

        String oldSessionId = session.getId();

        mockMvc.perform(
                        post(LOGOUT_URL)
                                .session(session)
                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/login?logout"))

                .andExpect(unauthenticated());

        assertTrue(session.isInvalid());

        Cookie staleCookie =
                new Cookie("JSESSIONID", oldSessionId);

        mockMvc.perform(
                        get(DASHBOARD_URL)

                                .cookie(staleCookie)

                                .with(request -> {

                                    request.setRequestedSessionId(
                                            oldSessionId
                                    );

                                    request.setRequestedSessionIdValid(
                                            false
                                    );

                                    request.setRequestedSessionIdFromCookie(
                                            true
                                    );

                                    return request;
                                })
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl(LOGIN_URL))

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-10: STATELESS API AUTHENTICATION
    // ==========================================

    @Test
    @DisplayName("TC-10: Successful REST API authentication does not create session")
    void shouldKeepRestApiAuthenticationStateless()
            throws Exception {

        User user = createTestUser("Stateless API User");

        MvcResult result = mockMvc.perform(
                        get(API_EXPENSE_URL)
                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content").isArray())

                .andExpect(jsonPath("$.totalElements").value(0))

                .andReturn();

        assertNull(
                result.getRequest().getSession(false),
                "REST API must not create HTTP session"
        );

        assertNull(
                result.getResponse().getCookie("JSESSIONID")
        );
    }

    // ==========================================
    // TC-11: API AUTHENTICATION DOES NOT PERSIST
    // ==========================================

    @Test
    @DisplayName("TC-11: Every REST API request requires independent authentication")
    void shouldRequireAuthenticationForEveryApiRequest()
            throws Exception {

        User user = createTestUser("Independent API User");

        MvcResult firstRequest = mockMvc.perform(
                        get(API_EXPENSE_URL)
                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andReturn();

        assertNull(
                firstRequest.getRequest().getSession(false)
        );

        mockMvc.perform(get(API_EXPENSE_URL))

                .andExpect(status().isUnauthorized())

                .andExpect(jsonPath("$.status").value(401))

                .andExpect(
                        jsonPath("$.error").value("Unauthorized")
                )

                .andExpect(
                        jsonPath("$.message")
                                .value("Authentication is required")
                )

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-12: WEB SESSION CANNOT BYPASS API AUTH
    // ==========================================

    @Test
    @DisplayName("TC-12: Authenticated web session cannot bypass REST API authentication")
    void shouldRejectApiAccessUsingOnlyWebSession()
            throws Exception {

        User user = createTestUser("Web API Isolation User");

        MockHttpSession webSession =
                loginAndGetSession(user);

        assertSessionPrincipal(
                webSession,
                user.getEmail()
        );

        mockMvc.perform(
                        get(API_EXPENSE_URL)
                                .session(webSession)
                )

                .andExpect(status().isUnauthorized())

                .andExpect(jsonPath("$.status").value(401))

                .andExpect(
                        jsonPath("$.error").value("Unauthorized")
                );

        assertFalse(webSession.isInvalid());

        assertSessionPrincipal(
                webSession,
                user.getEmail()
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(webSession)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(user.getEmail())
                );
    }

    // ==========================================
    // TC-13: API AUTH CANNOT BYPASS WEB LOGIN
    // CORRECTED REDIRECT ASSERTION
    // ==========================================

    @Test
    @DisplayName("TC-13: REST API authentication cannot bypass web form login")
    void shouldRejectWebAccessUsingOnlyApiCredentials()
            throws Exception {

        User user = createTestUser("API Web Isolation User");

        MvcResult apiResult = mockMvc.perform(
                        get(API_EXPENSE_URL)
                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andReturn();

        assertNull(
                apiResult.getRequest().getSession(false)
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .with(
                                        httpBasic(
                                                user.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl(LOGIN_URL))

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-14: INDEPENDENT USER SESSIONS
    // ==========================================

    @Test
    @DisplayName("TC-14: Separate users maintain independent authenticated sessions")
    void shouldMaintainIndependentUserSessions()
            throws Exception {

        User firstUser = createTestUser("First Session User");

        User secondUser = createTestUser("Second Session User");

        MockHttpSession firstSession =
                loginAndGetSession(firstUser);

        MockHttpSession secondSession =
                loginAndGetSession(secondUser);

        assertNotEquals(
                firstSession.getId(),
                secondSession.getId()
        );

        assertSessionPrincipal(
                firstSession,
                firstUser.getEmail()
        );

        assertSessionPrincipal(
                secondSession,
                secondUser.getEmail()
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(firstSession)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(firstUser.getEmail())
                );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(secondSession)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(secondUser.getEmail())
                );

        mockMvc.perform(
                        post(LOGOUT_URL)
                                .session(firstSession)
                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl("/login?logout"))

                .andExpect(unauthenticated());

        assertTrue(firstSession.isInvalid());

        assertFalse(secondSession.isInvalid());

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(secondSession)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(secondUser.getEmail())
                );
    }

    // ==========================================
    // TC-15: CROSS-USER RESOURCE ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-15: Authenticated user cannot access another user's expense")
    void shouldRejectCrossUserFinancialResourceAccess()
            throws Exception {

        User owner = createTestUser("Expense Owner");

        User otherUser =
                createTestUser("Unauthorized Resource User");

        Expense privateExpense =
                createTestExpense(owner);

        String expenseUrl =
                API_EXPENSE_URL + "/" + privateExpense.getId();

        // The owner can access the expense.

        mockMvc.perform(
                        get(expenseUrl)
                                .with(
                                        httpBasic(
                                                owner.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.id").value(privateExpense.getId())
                )

                .andExpect(
                        jsonPath("$.title").value("Private Session Expense")
                );

        // Another authenticated user cannot access it.

        mockMvc.perform(
                        get(expenseUrl)
                                .with(
                                        httpBasic(
                                                otherUser.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isNotFound())

                .andExpect(jsonPath("$.status").value(404))

                .andExpect(jsonPath("$.title").doesNotExist());

        // Expense collection must also remain isolated.

        mockMvc.perform(
                        get(API_EXPENSE_URL)
                                .with(
                                        httpBasic(
                                                otherUser.getEmail(),
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.content").isEmpty())

                .andExpect(jsonPath("$.totalElements").value(0));

        Expense storedExpense = expenseRepository
                .findByIdAndUserId(
                        privateExpense.getId(),
                        owner.getId()
                )
                .orElseThrow();

        assertEquals(
                "Private Session Expense",
                storedExpense.getTitle()
        );

        assertEquals(
                0,
                new BigDecimal("850.00")
                        .compareTo(storedExpense.getAmount())
        );

        assertEquals(
                1L,
                expenseRepository.countByUserId(owner.getId())
        );

        assertEquals(
                0L,
                expenseRepository.countByUserId(otherUser.getId())
        );
    }

    // ==========================================
    // HELPER: LOGIN AND GET AUTHENTICATED SESSION
    // ==========================================

    private MockHttpSession loginAndGetSession(
            User user
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        post(LOGIN_URL)
                                .param("email", user.getEmail())
                                .param("password", TEST_PASSWORD)
                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(redirectedUrl(DASHBOARD_URL))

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
                "Successful web login must create a session"
        );

        assertFalse(session.isInvalid());

        assertSessionPrincipal(
                session,
                user.getEmail()
        );

        return session;
    }

    // ==========================================
    // HELPER: VERIFY SESSION PRINCIPAL
    // ==========================================

    private void assertSessionPrincipal(
            MockHttpSession session,
            String expectedEmail
    ) {

        assertNotNull(session);

        assertFalse(session.isInvalid());

        Object storedContext =
                session.getAttribute(SECURITY_CONTEXT_KEY);

        assertNotNull(
                storedContext,
                "Authenticated session must store security context"
        );

        assertInstanceOf(
                SecurityContext.class,
                storedContext
        );

        SecurityContext securityContext =
                (SecurityContext) storedContext;

        assertNotNull(
                securityContext.getAuthentication()
        );

        assertTrue(
                securityContext
                        .getAuthentication()
                        .isAuthenticated()
        );

        assertEquals(
                expectedEmail,
                securityContext
                        .getAuthentication()
                        .getName()
        );
    }

    // ==========================================
    // HELPER: CREATE TEMPORARY TEST USER
    // ==========================================

    private User createTestUser(String name) {

        User user = new User();

        user.setName(name);

        user.setEmail(
                "session-security-"
                        + UUID.randomUUID()
                        + "@fintrack.example"
        );

        user.setPassword(
                passwordEncoder.encode(TEST_PASSWORD)
        );

        user.setRole("ROLE_USER");

        User savedUser =
                userRepository.saveAndFlush(user);

        testUsers.add(savedUser);

        assertNotNull(savedUser.getId());

        return savedUser;
    }

    // ==========================================
    // HELPER: CREATE PRIVATE TEST EXPENSE
    // ==========================================

    private Expense createTestExpense(User user) {

        Expense expense = new Expense();

        expense.setTitle("Private Session Expense");

        expense.setAmount(new BigDecimal("850.00"));

        expense.setCategory("Food");

        expense.setDate(LocalDate.of(2098, 2, 15));

        expense.setPaymentMethod("UPI");

        expense.setUser(user);

        Expense savedExpense =
                expenseRepository.saveAndFlush(expense);

        assertNotNull(savedExpense.getId());

        return savedExpense;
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
                            "jdbc:h2:mem:fintrack_session_security_test"
                    ),
                    "Unsafe database configuration: " + databaseUrl
            );
        }
    }
}