
package com.expensetracker.security;

import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.mock.web.MockHttpSession;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.context.ActiveProfiles;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.SQLException;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:fintrack_web_security_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
@DisplayName("FinTrack Web Security Integration Tests")
class WebSecurityTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DataSource dataSource;

    private MockMvc mockMvc;

    private static final String TEST_PASSWORD =
            "FinTrack@WebSecurity123";

    private static final String TEST_USER_NAME =
            "FinTrack Web Security User";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws SQLException {

        // Safety check before any database operation.

        verifyIsolatedTestDatabase();

        // Apply the actual Spring Security filter chain.

        mockMvc = MockMvcBuilders

                .webAppContextSetup(applicationContext)

                .apply(springSecurity())

                .build();
    }

    // ==========================================
    // TC-01: PUBLIC LOGIN PAGE
    // ==========================================

    @Test
    @DisplayName("TC-01: Allow anonymous access to login page")
    void shouldAllowPublicLoginPage() throws Exception {

        mockMvc.perform(
                        get("/login")
                )

                .andExpect(status().isOk())

                .andExpect(view().name("login"))

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-02: PUBLIC REGISTRATION PAGE
    // ==========================================

    @Test
    @DisplayName("TC-02: Allow anonymous access to registration page")
    void shouldAllowPublicRegistrationPage()
            throws Exception {

        mockMvc.perform(
                        get("/register")
                )

                .andExpect(status().isOk())

                .andExpect(view().name("register"))

                .andExpect(
                        model().attributeExists("user")
                )

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-03: PUBLIC CSS RESOURCE
    // ==========================================

    @Test
    @DisplayName("TC-03: Allow anonymous access to CSS resources")
    void shouldAllowPublicCssResource()
            throws Exception {

        mockMvc.perform(
                        get("/css/theme.css")
                )

                .andExpect(status().isOk())

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-04: PUBLIC JAVASCRIPT RESOURCE
    // ==========================================

    @Test
    @DisplayName("TC-04: Allow anonymous access to JavaScript resources")
    void shouldAllowPublicJavaScriptResource()
            throws Exception {

        mockMvc.perform(
                        get("/js/theme.js")
                )

                .andExpect(status().isOk())

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-05: PROTECTED DASHBOARD
    // ==========================================

    @Test
    @DisplayName("TC-05: Protect dashboard from anonymous access")
    void shouldProtectDashboard()
            throws Exception {

        assertLoginRedirect("/");
    }

    // ==========================================
    // TC-06: PROTECTED TRANSACTIONS
    // ==========================================

    @Test
    @DisplayName("TC-06: Protect transactions page")
    void shouldProtectTransactionsPage()
            throws Exception {

        assertLoginRedirect("/transactions");
    }

    // ==========================================
    // TC-07: PROTECTED INCOME PAGE
    // ==========================================

    @Test
    @DisplayName("TC-07: Protect income page")
    void shouldProtectIncomePage()
            throws Exception {

        assertLoginRedirect("/incomes");
    }

    // ==========================================
    // TC-08: PROTECTED BUDGETS PAGE
    // ==========================================

    @Test
    @DisplayName("TC-08: Protect budgets page")
    void shouldProtectBudgetsPage()
            throws Exception {

        assertLoginRedirect("/budgets");
    }

    // ==========================================
    // TC-09: PROTECTED ANALYTICS PAGE
    // ==========================================

    @Test
    @DisplayName("TC-09: Protect analytics page")
    void shouldProtectAnalyticsPage()
            throws Exception {

        assertLoginRedirect("/analytics");
    }

    // ==========================================
    // TC-10: PROTECTED REPORTS PAGE
    // ==========================================

    @Test
    @DisplayName("TC-10: Protect financial reports page")
    void shouldProtectReportsPage()
            throws Exception {

        assertLoginRedirect("/reports");
    }

    // ==========================================
    // TC-11: PROTECTED INSIGHTS PAGE
    // ==========================================

    @Test
    @DisplayName("TC-11: Protect financial insights page")
    void shouldProtectInsightsPage()
            throws Exception {

        assertLoginRedirect("/insights");
    }

    // ==========================================
    // TC-12: PROTECTED ADD EXPENSE PAGE
    // ==========================================

    @Test
    @DisplayName("TC-12: Protect add expense page")
    void shouldProtectAddExpensePage()
            throws Exception {

        assertLoginRedirect("/expenses/add");
    }

    // ==========================================
    // TC-13: PROTECTED ADD INCOME PAGE
    // ==========================================

    @Test
    @DisplayName("TC-13: Protect add income page")
    void shouldProtectAddIncomePage()
            throws Exception {

        assertLoginRedirect("/incomes/add");
    }

    // ==========================================
    // TC-14: PROTECTED ADD BUDGET PAGE
    // ==========================================

    @Test
    @DisplayName("TC-14: Protect add budget page")
    void shouldProtectAddBudgetPage()
            throws Exception {

        assertLoginRedirect("/budgets/add");
    }

    // ==========================================
    // TC-15: VALID FORM LOGIN
    // ==========================================

    @Test
    @DisplayName("TC-15: Authenticate valid registered user")
    void shouldAuthenticateValidRegisteredUser()
            throws Exception {

        User user = createTestUser();

        try {

            assertNotNull(user.getId());

            assertNotEquals(
                    TEST_PASSWORD,
                    user.getPassword()
            );

            assertTrue(
                    passwordEncoder.matches(
                            TEST_PASSWORD,
                            user.getPassword()
                    )
            );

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

                                    .with(csrf())
                    )

                    .andExpect(
                            status().is3xxRedirection()
                    )

                    .andExpect(redirectedUrl("/"))

                    .andExpect(

                            authenticated()

                                    .withUsername(
                                            user.getEmail()
                                    )

                                    .withRoles("USER")
                    );

        } finally {

            deleteTestUser(user);
        }
    }

    // ==========================================
    // TC-16: INCORRECT PASSWORD
    // ==========================================

    @Test
    @DisplayName("TC-16: Reject incorrect login password")
    void shouldRejectIncorrectLoginPassword()
            throws Exception {

        User user = createTestUser();

        try {

            mockMvc.perform(

                            post("/login")

                                    .param(
                                            "email",
                                            user.getEmail()
                                    )

                                    .param(
                                            "password",
                                            "IncorrectPassword123"
                                    )

                                    .with(csrf())
                    )

                    .andExpect(
                            status().is3xxRedirection()
                    )

                    .andExpect(
                            redirectedUrl("/login?error")
                    )

                    .andExpect(unauthenticated());

        } finally {

            deleteTestUser(user);
        }
    }

    // ==========================================
    // TC-17: UNREGISTERED EMAIL
    // ==========================================

    @Test
    @DisplayName("TC-17: Reject unregistered email login")
    void shouldRejectUnregisteredEmail()
            throws Exception {

        String unknownEmail =
                "unknown-" + UUID.randomUUID()
                        + "@fintrack.example";

        assertFalse(
                userRepository.existsByEmail(
                        unknownEmail
                )
        );

        mockMvc.perform(

                        post("/login")

                                .param(
                                        "email",
                                        unknownEmail
                                )

                                .param(
                                        "password",
                                        TEST_PASSWORD
                                )

                                .with(csrf())
                )

                .andExpect(
                        status().is3xxRedirection()
                )

                .andExpect(
                        redirectedUrl("/login?error")
                )

                .andExpect(unauthenticated());
    }

    // ==========================================
    // TC-18: UPPERCASE EMAIL AUTHENTICATION
    // ==========================================

    @Test
    @DisplayName("TC-18: Authenticate normalized uppercase email")
    void shouldAuthenticateUppercaseEmail()
            throws Exception {

        User user = createTestUser();

        try {

            String uppercaseEmail =
                    user.getEmail()
                            .toUpperCase(Locale.ROOT);

            mockMvc.perform(

                            post("/login")

                                    .param(
                                            "email",
                                            uppercaseEmail
                                    )

                                    .param(
                                            "password",
                                            TEST_PASSWORD
                                    )

                                    .with(csrf())
                    )

                    .andExpect(
                            status().is3xxRedirection()
                    )

                    .andExpect(redirectedUrl("/"))

                    .andExpect(

                            authenticated()

                                    .withUsername(
                                            user.getEmail()
                                    )

                                    .withRoles("USER")
                    );

        } finally {

            deleteTestUser(user);
        }
    }

    // ==========================================
    // TC-19: EMPTY LOGIN CREDENTIALS
    // ==========================================

    @Test
    @DisplayName("TC-19: Reject empty or missing login credentials")
    void shouldRejectEmptyLoginCredentials()
            throws Exception {

        // Empty email and password.

        mockMvc.perform(

                        post("/login")

                                .param("email", "")

                                .param("password", "")

                                .with(csrf())
                )

                .andExpect(
                        status().is3xxRedirection()
                )

                .andExpect(
                        redirectedUrl("/login?error")
                )

                .andExpect(unauthenticated());

        // Missing email and password parameters.

        mockMvc.perform(

                        post("/login")

                                .with(csrf())
                )

                .andExpect(
                        status().is3xxRedirection()
                )

                .andExpect(
                        redirectedUrl("/login?error")
                )

                .andExpect(unauthenticated());

        // Existing email with an empty password.

        User user = createTestUser();

        try {

            mockMvc.perform(

                            post("/login")

                                    .param(
                                            "email",
                                            user.getEmail()
                                    )

                                    .param("password", "")

                                    .with(csrf())
                    )

                    .andExpect(
                            status().is3xxRedirection()
                    )

                    .andExpect(
                            redirectedUrl("/login?error")
                    )

                    .andExpect(unauthenticated());

        } finally {

            deleteTestUser(user);
        }
    }

    // ==========================================
    // TC-20: AUTHENTICATED DASHBOARD ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-20: Access dashboard using actual login session")
    void shouldAllowAuthenticatedDashboardAccess()
            throws Exception {

        User user = createTestUser();

        try {

            // Perform actual form authentication.

            MvcResult loginResult = mockMvc.perform(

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

                    .andExpect(
                            status().is3xxRedirection()
                    )

                    .andExpect(redirectedUrl("/"))

                    .andExpect(

                            authenticated()

                                    .withUsername(
                                            user.getEmail()
                                    )
                    )

                    .andReturn();

            // Retrieve the authenticated HTTP session.

            MockHttpSession session =
                    (MockHttpSession) loginResult

                            .getRequest()

                            .getSession(false);

            assertNotNull(
                    session,
                    "Successful web login must create a session"
            );

            // Access the protected dashboard.

            mockMvc.perform(

                            get("/")

                                    .session(session)
                    )

                    .andExpect(status().isOk())

                    .andExpect(view().name("index"))

                    .andExpect(

                            authenticated()

                                    .withUsername(
                                            user.getEmail()
                                    )
                    )

                    .andExpect(

                            model().attribute(
                                    "userName",
                                    TEST_USER_NAME
                            )
                    )

                    .andExpect(

                            model().attributeExists(

                                    "expenses",

                                    "totalExpenses",

                                    "totalIncome",

                                    "netSavings"
                            )
                    );

            // The same route without the session
            // must still require authentication.

            assertLoginRedirect("/");

        } finally {

            deleteTestUser(user);
        }
    }

    // ==========================================
    // HELPER: VERIFY PROTECTED ROUTE
    // ==========================================

    private void assertLoginRedirect(
            String path
    ) throws Exception {

        mockMvc.perform(
                        get(path)
                )

                .andExpect(
                        status().is3xxRedirection()
                )

                .andExpect(result -> {

                    String location = result

                            .getResponse()

                            .getRedirectedUrl();

                    assertNotNull(
                            location,
                            "Expected login redirect for " + path
                    );

                    assertTrue(

                            location.equals("/login")

                                    || location.endsWith("/login"),

                            "Expected login redirect but got: "
                                    + location
                    );
                })

                .andExpect(unauthenticated());
    }

    // ==========================================
    // HELPER: CREATE ISOLATED TEST USER
    // ==========================================

    private User createTestUser() {

        User user = new User();

        user.setName(TEST_USER_NAME);

        user.setEmail(

                "web-security-"

                        + UUID.randomUUID()

                        + "@fintrack.example"
        );

        user.setPassword(

                passwordEncoder.encode(
                        TEST_PASSWORD
                )
        );

        user.setRole("ROLE_USER");

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: DELETE ONLY CREATED TEST USER
    // ==========================================

    private void deleteTestUser(User user) {

        if (user != null && user.getId() != null) {

            userRepository.deleteById(
                    user.getId()
            );

            userRepository.flush();
        }
    }

    // ==========================================
    // HELPER: TEST DATABASE SAFETY CHECK
    // ==========================================

    private void verifyIsolatedTestDatabase()
            throws SQLException {

        try (
                Connection connection =
                        dataSource.getConnection()
        ) {

            String databaseUrl = connection

                    .getMetaData()

                    .getURL();

            assertNotNull(databaseUrl);

            assertTrue(

                    databaseUrl.startsWith(
                            "jdbc:h2:mem:fintrack_web_security_test"
                    ),

                    "Unsafe database configuration: "
                            + databaseUrl
            );
        }
    }
}
