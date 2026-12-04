package com.expensetracker.integration;

import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.SQLException;

import java.util.Locale;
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
                "spring.datasource.url=jdbc:h2:mem:fintrack_user_integration_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
@DisplayName("FinTrack User Authentication Integration Tests")
class UserAuthenticationIntegrationTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DataSource dataSource;

    private MockMvc mockMvc;

    private String testEmail;

    private long initialUserCount;

    private static final String TEST_NAME =
            "FinTrack Integration User";

    private static final String TEST_PASSWORD =
            "FinTrack@Integration123";

    private static final String REGISTER_URL =
            "/register";

    private static final String LOGIN_URL =
            "/login";

    private static final String LOGOUT_URL =
            "/logout";

    private static final String DASHBOARD_URL =
            "/";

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

        verifyIsolatedTestDatabase();

        testEmail =
                "integration-"
                        + UUID.randomUUID()
                        + "@fintrack.example";

        initialUserCount =
                userRepository.count();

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

        if (testEmail != null) {

            userRepository.findByEmail(testEmail)
                    .ifPresent(user -> {

                        userRepository.delete(user);

                        userRepository.flush();
                    });
        }
    }

    // ==========================================
    // TC-01: REGISTRATION PAGE ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-01: Anonymous user can access registration page")
    void shouldAllowRegistrationPageAccess()
            throws Exception {

        mockMvc.perform(get(REGISTER_URL))

                .andExpect(status().isOk())

                .andExpect(view().name("register"))

                .andExpect(model().attributeExists("user"))

                .andExpect(unauthenticated());

        assertEquals(
                initialUserCount,
                userRepository.count()
        );

        assertFalse(
                userRepository.existsByEmail(testEmail)
        );
    }

    // ==========================================
    // TC-02: REGISTRATION AND PERSISTENCE
    // ==========================================

    @Test
    @DisplayName("TC-02: Valid registration persists a new user")
    void shouldRegisterAndPersistUser()
            throws Exception {

        registerSuccessfully();

        User storedUser = findRegisteredUser();

        assertNotNull(storedUser.getId());

        assertEquals(
                TEST_NAME,
                storedUser.getName()
        );

        assertEquals(
                testEmail,
                storedUser.getEmail()
        );

        assertEquals(
                initialUserCount + 1,
                userRepository.count()
        );
    }

    // ==========================================
    // TC-03: USER DATA NORMALIZATION
    // ==========================================

    @Test
    @DisplayName("TC-03: Registration normalizes name and email")
    void shouldNormalizeRegistrationData()
            throws Exception {

        String uppercaseEmail =
                testEmail.toUpperCase(Locale.ROOT);

        performRegistration(
                "  " + TEST_NAME + "  ",
                uppercaseEmail,
                TEST_PASSWORD,
                TEST_PASSWORD
        )

                .andExpect(status().is3xxRedirection())

                .andExpect(
                        redirectedUrl("/login?registered")
                );

        User storedUser = findRegisteredUser();

        assertEquals(
                TEST_NAME,
                storedUser.getName()
        );

        assertEquals(
                testEmail,
                storedUser.getEmail()
        );

        assertEquals(
                initialUserCount + 1,
                userRepository.count()
        );
    }

    // ==========================================
    // TC-04: PASSWORD SECURITY AND ROLE
    // ==========================================

    @Test
    @DisplayName("TC-04: Registration stores BCrypt password and default user role")
    void shouldStoreEncodedPasswordAndDefaultRole()
            throws Exception {

        registerSuccessfully();

        User storedUser = findRegisteredUser();

        String encodedPassword =
                storedUser.getPassword();

        assertNotNull(encodedPassword);

        assertNotEquals(
                TEST_PASSWORD,
                encodedPassword
        );

        assertTrue(
                encodedPassword.matches(
                        "^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$"
                ),
                "Stored password must use BCrypt format"
        );

        assertTrue(
                passwordEncoder.matches(
                        TEST_PASSWORD,
                        encodedPassword
                )
        );

        assertFalse(
                passwordEncoder.matches(
                        "IncorrectPassword123",
                        encodedPassword
                )
        );

        assertEquals(
                "ROLE_USER",
                storedUser.getRole()
        );
    }

    // ==========================================
    // TC-05: DUPLICATE EMAIL REJECTION
    // ==========================================

    @Test
    @DisplayName("TC-05: Duplicate registration does not overwrite existing user")
    void shouldRejectDuplicateRegistration()
            throws Exception {

        registerSuccessfully();

        User originalUser =
                findRegisteredUser();

        Long originalUserId =
                originalUser.getId();

        String originalPassword =
                originalUser.getPassword();

        performRegistration(
                "Duplicate Integration User",
                testEmail.toUpperCase(Locale.ROOT),
                "DifferentPassword123",
                "DifferentPassword123"
        )

                .andExpect(status().isOk())

                .andExpect(view().name("register"))

                .andExpect(unauthenticated());

        assertEquals(
                initialUserCount + 1,
                userRepository.count()
        );

        User storedUser =
                findRegisteredUser();

        assertEquals(
                originalUserId,
                storedUser.getId()
        );

        assertEquals(
                TEST_NAME,
                storedUser.getName()
        );

        assertEquals(
                originalPassword,
                storedUser.getPassword()
        );

        assertTrue(
                passwordEncoder.matches(
                        TEST_PASSWORD,
                        storedUser.getPassword()
                )
        );
    }

    // ==========================================
    // TC-06: PASSWORD CONFIRMATION MISMATCH
    // ==========================================

    @Test
    @DisplayName("TC-06: Mismatched passwords prevent registration")
    void shouldRejectPasswordConfirmationMismatch()
            throws Exception {

        performRegistration(
                TEST_NAME,
                testEmail,
                TEST_PASSWORD,
                "DifferentPassword123"
        )

                .andExpect(status().isOk())

                .andExpect(view().name("register"))

                .andExpect(unauthenticated());

        assertFalse(
                userRepository.existsByEmail(testEmail)
        );

        assertEquals(
                initialUserCount,
                userRepository.count()
        );
    }

    // ==========================================
    // TC-07: INVALID REGISTRATION VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-07: Invalid registration fields prevent database persistence")
    void shouldRejectInvalidRegistrationFields()
            throws Exception {

        performRegistration(
                "",
                testEmail,
                "123",
                "123"
        )

                .andExpect(status().isOk())

                .andExpect(view().name("register"))

                .andExpect(
                        model().attributeHasFieldErrors(
                                "user",
                                "name",
                                "password"
                        )
                )

                .andExpect(unauthenticated());

        assertFalse(
                userRepository.existsByEmail(testEmail)
        );

        assertEquals(
                initialUserCount,
                userRepository.count()
        );
    }

    // ==========================================
    // TC-08: REGISTRATION AND LOGIN
    // ==========================================

    @Test
    @DisplayName("TC-08: Newly registered user can authenticate")
    void shouldAuthenticateNewlyRegisteredUser()
            throws Exception {

        registerSuccessfully();

        User registeredUser =
                findRegisteredUser();

        assertNotNull(registeredUser.getId());

        MockHttpSession session =
                loginAndGetSession();

        assertNotNull(session);

        assertFalse(session.isInvalid());

        assertSessionPrincipal(
                session,
                registeredUser.getEmail()
        );

        assertEquals(
                initialUserCount + 1,
                userRepository.count()
        );
    }

    // ==========================================
    // TC-09: COMPLETE WEB AUTHENTICATION WORKFLOW
    // ==========================================

    @Test
    @DisplayName("TC-09: Registration, login, dashboard and logout workflow")
    void shouldCompleteWebAuthenticationWorkflow()
            throws Exception {

        // Step 1: Register user.

        registerSuccessfully();

        User registeredUser =
                findRegisteredUser();

        Long registeredUserId =
                registeredUser.getId();

        // Step 2: Authenticate user.

        MockHttpSession session =
                loginAndGetSession();

        assertSessionPrincipal(
                session,
                testEmail
        );

        String originalSessionId =
                session.getId();

        // Step 3: Access protected dashboard.

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(session)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(testEmail)
                                .withRoles("USER")
                );

        // Step 4: Secure logout.

        mockMvc.perform(
                        post(LOGOUT_URL)
                                .session(session)
                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(
                        redirectedUrl("/login?logout")
                )

                .andExpect(unauthenticated())

                .andExpect(cookie().exists("JSESSIONID"))

                .andExpect(
                        cookie().maxAge("JSESSIONID", 0)
                );

        assertTrue(
                session.isInvalid()
        );

        // Step 5: Old session identifier cannot
        // restore authentication in MockMvc.

        mockMvc.perform(
                        get(DASHBOARD_URL)

                                .cookie(
                                        new Cookie(
                                                "JSESSIONID",
                                                originalSessionId
                                        )
                                )

                                .with(request -> {

                                    request.setRequestedSessionId(
                                            originalSessionId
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

        // Step 6: Logout must not delete account.

        User storedUser =
                findRegisteredUser();

        assertEquals(
                registeredUserId,
                storedUser.getId()
        );

        assertEquals(
                initialUserCount + 1,
                userRepository.count()
        );
    }

    // ==========================================
    // TC-10: WEB AND REST API WORKFLOW
    // ==========================================

    @Test
    @DisplayName("TC-10: Registered user can access REST API using independent authentication")
    void shouldCompleteWebAndApiAuthenticationWorkflow()
            throws Exception {

        // Step 1: Register a real user.

        registerSuccessfully();

        User registeredUser =
                findRegisteredUser();

        // Step 2: Login through web security.

        MockHttpSession webSession =
                loginAndGetSession();

        assertSessionPrincipal(
                webSession,
                registeredUser.getEmail()
        );

        // Step 3: Web session alone must not
        // authenticate the REST API.

        mockMvc.perform(
                        get(API_EXPENSE_URL)
                                .session(webSession)
                )

                .andExpect(status().isUnauthorized())

                .andExpect(
                        jsonPath("$.status").value(401)
                )

                .andExpect(
                        jsonPath("$.error")
                                .value("Unauthorized")
                );

        // Step 4: Authenticate REST API independently.

        MvcResult apiResult = mockMvc.perform(
                        get(API_EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                testEmail,
                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.content").isArray()
                )

                .andExpect(
                        jsonPath("$.content").isEmpty()
                )

                .andExpect(
                        jsonPath("$.totalElements").value(0)
                )

                .andReturn();

        // Step 5: REST API must remain stateless.

        assertNull(
                apiResult.getRequest().getSession(false),
                "REST API must not create a session"
        );

        assertNull(
                apiResult.getResponse()
                        .getCookie("JSESSIONID")
        );

        // Step 6: Invalid API credentials rejected.

        mockMvc.perform(
                        get(API_EXPENSE_URL)

                                .with(
                                        httpBasic(
                                                testEmail,
                                                "IncorrectPassword123"
                                        )
                                )
                )

                .andExpect(status().isUnauthorized())

                .andExpect(
                        jsonPath("$.status").value(401)
                );

        // Step 7: Existing web session remains valid.

        assertFalse(
                webSession.isInvalid()
        );

        assertSessionPrincipal(
                webSession,
                testEmail
        );

        mockMvc.perform(
                        get(DASHBOARD_URL)
                                .session(webSession)
                )

                .andExpect(status().isOk())

                .andExpect(
                        authenticated()
                                .withUsername(testEmail)
                );

        assertEquals(
                initialUserCount + 1,
                userRepository.count()
        );
    }

    // ==========================================
    // HELPER: PERFORM REGISTRATION
    // ==========================================

    private ResultActions performRegistration(
            String name,
            String email,
            String password,
            String confirmPassword
    ) throws Exception {

        return mockMvc.perform(
                post(REGISTER_URL)

                        .param("name", name)

                        .param("email", email)

                        .param("password", password)

                        .param(
                                "confirmPassword",
                                confirmPassword
                        )

                        .with(csrf())
        );
    }

    // ==========================================
    // HELPER: SUCCESSFUL REGISTRATION
    // ==========================================

    private void registerSuccessfully()
            throws Exception {

        performRegistration(
                TEST_NAME,
                testEmail,
                TEST_PASSWORD,
                TEST_PASSWORD
        )

                .andExpect(status().is3xxRedirection())

                .andExpect(
                        redirectedUrl("/login?registered")
                )

                .andExpect(unauthenticated());

        assertTrue(
                userRepository.existsByEmail(testEmail)
        );
    }

    // ==========================================
    // HELPER: FIND REGISTERED USER
    // ==========================================

    private User findRegisteredUser() {

        return userRepository.findByEmail(testEmail)

                .orElseThrow(
                        () -> new AssertionError(
                                "Registered user not found"
                        )
                );
    }

    // ==========================================
    // HELPER: LOGIN AND GET SESSION
    // ==========================================

    private MockHttpSession loginAndGetSession()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        post(LOGIN_URL)

                                .param("email", testEmail)

                                .param(
                                        "password",
                                        TEST_PASSWORD
                                )

                                .with(csrf())
                )

                .andExpect(status().is3xxRedirection())

                .andExpect(
                        redirectedUrl(DASHBOARD_URL)
                )

                .andExpect(
                        authenticated()
                                .withUsername(testEmail)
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

        assertFalse(
                session.isInvalid()
        );

        assertSessionPrincipal(
                session,
                testEmail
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

        assertFalse(
                session.isInvalid()
        );

        Object storedContext =
                session.getAttribute(
                        SECURITY_CONTEXT_KEY
                );

        assertNotNull(
                storedContext
        );

        SecurityContext securityContext =
                assertInstanceOf(
                        SecurityContext.class,
                        storedContext
                );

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
    // HELPER: DATABASE SAFETY CHECK
    // ==========================================

    private void verifyIsolatedTestDatabase()
            throws SQLException {

        try (
                Connection connection =
                        dataSource.getConnection()
        ) {

            String databaseUrl =
                    connection
                            .getMetaData()
                            .getURL();

            assertNotNull(databaseUrl);

            assertTrue(
                    databaseUrl.startsWith(
                            "jdbc:h2:mem:fintrack_user_integration_test"
                    ),
                    "Unsafe database configuration: "
                            + databaseUrl
            );
        }
    }
}