
package com.expensetracker.security;

import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.mock.web.MockHttpSession;

import org.springframework.security.crypto.password.PasswordEncoder;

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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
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
                "spring.datasource.url=jdbc:h2:mem:fintrack_api_security_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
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
@DisplayName("FinTrack REST API Security Integration Tests")
class RestApiSecurityTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DataSource dataSource;

    private MockMvc mockMvc;

    private User testUser;

    private static final String BASE_URL =
            "/api/v1";

    private static final String TEST_PASSWORD =
            "FinTrack@ApiSecurity123";

    private static final String TEST_USER_NAME =
            "FinTrack API Security User";

    private static final String TEST_MONTH =
            "1";

    private static final String TEST_YEAR =
            "2098";

    private static final String AUTHENTICATION_MESSAGE =
            "Authentication is required";

    private static final String AUTHENTICATION_REALM =
            "Basic realm=\"FinTrack API\"";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws SQLException {

        // Verify isolated database before test writes.

        verifyIsolatedTestDatabase();

        testUser = null;

        // Apply actual Spring Security filters.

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

        if (testUser != null
                && testUser.getId() != null) {

            verifyIsolatedTestDatabase();

            userRepository.deleteById(
                    testUser.getId()
            );

            userRepository.flush();
        }
    }

    // ==========================================
    // TC-01: ANONYMOUS EXPENSE API
    // ==========================================

    @Test
    @DisplayName("TC-01: Reject anonymous expense API access")
    void shouldRejectAnonymousExpenseApi()
            throws Exception {

        assertUnauthorized(
                mockMvc.perform(
                        get(BASE_URL + "/expenses")
                )
        );
    }

    // ==========================================
    // TC-02: ANONYMOUS INCOME API
    // ==========================================

    @Test
    @DisplayName("TC-02: Reject anonymous income API access")
    void shouldRejectAnonymousIncomeApi()
            throws Exception {

        assertUnauthorized(
                mockMvc.perform(
                        get(BASE_URL + "/incomes")
                )
        );
    }

    // ==========================================
    // TC-03: ANONYMOUS BUDGET API
    // ==========================================

    @Test
    @DisplayName("TC-03: Reject anonymous budget API access")
    void shouldRejectAnonymousBudgetApi()
            throws Exception {

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/budgets")

                                .param(
                                        "month",
                                        TEST_MONTH
                                )

                                .param(
                                        "year",
                                        TEST_YEAR
                                )
                )
        );
    }

    // ==========================================
    // TC-04: ANONYMOUS ANALYTICS API
    // ==========================================

    @Test
    @DisplayName("TC-04: Reject anonymous analytics API access")
    void shouldRejectAnonymousAnalyticsApi()
            throws Exception {

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/analytics")

                                .param(
                                        "month",
                                        TEST_MONTH
                                )

                                .param(
                                        "year",
                                        TEST_YEAR
                                )
                )
        );
    }

    // ==========================================
    // TC-05: ANONYMOUS SUMMARY API
    // ==========================================

    @Test
    @DisplayName("TC-05: Reject anonymous financial summary API access")
    void shouldRejectAnonymousSummaryApi()
            throws Exception {

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/summary")

                                .param(
                                        "month",
                                        TEST_MONTH
                                )

                                .param(
                                        "year",
                                        TEST_YEAR
                                )
                )
        );
    }

    // ==========================================
    // TC-06: ANONYMOUS INSIGHTS API
    // ==========================================

    @Test
    @DisplayName("TC-06: Reject anonymous financial insights API access")
    void shouldRejectAnonymousInsightsApi()
            throws Exception {

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/insights")

                                .param(
                                        "month",
                                        TEST_MONTH
                                )

                                .param(
                                        "year",
                                        TEST_YEAR
                                )
                )
        );
    }

    // ==========================================
    // TC-07: ANONYMOUS CSRF ENDPOINT
    // ==========================================

    @Test
    @DisplayName("TC-07: Protect CSRF token endpoint")
    void shouldProtectCsrfTokenEndpoint()
            throws Exception {

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/csrf")
                )
        );
    }

    // ==========================================
    // TC-08: UNAUTHORIZED JSON CONTRACT
    // ==========================================

    @Test
    @DisplayName("TC-08: Return secure JSON authentication error")
    void shouldReturnUnauthorizedJsonResponse()
            throws Exception {

        MvcResult result = assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/expenses")

                                .accept(
                                        MediaType.APPLICATION_JSON
                                )
                )
        )

                .andExpect(

                        jsonPath("$.password")
                                .doesNotExist()
                )

                .andExpect(

                        jsonPath("$.email")
                                .doesNotExist()
                )

                .andExpect(

                        jsonPath("$.stackTrace")
                                .doesNotExist()
                )

                .andExpect(

                        jsonPath("$.exception")
                                .doesNotExist()
                )

                .andReturn();

        assertEquals(

                "UTF-8",

                result.getResponse()
                        .getCharacterEncoding()
        );

        assertNull(

                result.getResponse()
                        .getRedirectedUrl()
        );

        assertNull(

                result.getRequest()
                        .getSession(false),

                "Unauthorized API request must not create a session"
        );

        String responseBody = result

                .getResponse()

                .getContentAsString();

        assertFalse(
                responseBody.contains("Whitelabel")
        );

        assertFalse(
                responseBody.contains("<html")
        );

        assertFalse(
                responseBody.contains("java.lang.")
        );
    }

    // ==========================================
    // TC-09: INCORRECT BASIC PASSWORD
    // ==========================================

    @Test
    @DisplayName("TC-09: Reject incorrect HTTP Basic password")
    void shouldRejectIncorrectBasicPassword()
            throws Exception {

        User user = createTestUser();

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/expenses")

                                .with(

                                        httpBasic(

                                                user.getEmail(),

                                                "IncorrectPassword123"
                                        )
                                )
                )
        );
    }

    // ==========================================
    // TC-10: UNREGISTERED BASIC USERNAME
    // ==========================================

    @Test
    @DisplayName("TC-10: Reject unregistered HTTP Basic username")
    void shouldRejectUnregisteredBasicUsername()
            throws Exception {

        String unknownEmail =

                "unknown-api-"

                        + UUID.randomUUID()

                        + "@fintrack.example";

        assertFalse(

                userRepository.existsByEmail(
                        unknownEmail
                )
        );

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/expenses")

                                .with(

                                        httpBasic(

                                                unknownEmail,

                                                TEST_PASSWORD
                                        )
                                )
                )
        );
    }

    // ==========================================
    // TC-11: MALFORMED AUTHORIZATION HEADER
    // ==========================================

    @Test
    @DisplayName("TC-11: Reject malformed Basic authorization headers")
    void shouldRejectMalformedBasicAuthorization()
            throws Exception {

        // Invalid Base64 authorization value.

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/expenses")

                                .header(

                                        HttpHeaders.AUTHORIZATION,

                                        "Basic !!!invalid-base64!!!"
                                )
                )
        );

        // Base64 decodes to text without username/password separator.

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/expenses")

                                .header(

                                        HttpHeaders.AUTHORIZATION,

                                        "Basic bm9jb2xvbg=="
                                )
                )
        );

        // Unsupported authentication scheme.

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/expenses")

                                .header(

                                        HttpHeaders.AUTHORIZATION,

                                        "Bearer invalid-test-token"
                                )
                )
        );
    }

    // ==========================================
    // TC-12: AUTHENTICATED EXPENSE API
    // ==========================================

    @Test
    @DisplayName("TC-12: Allow authenticated expense API access")
    void shouldAllowAuthenticatedExpenseApi()
            throws Exception {

        User user = createTestUser();

        authenticatedGet(
                "/expenses",
                user
        )

                .andExpect(

                        jsonPath("$.content")
                                .isArray()
                )

                .andExpect(

                        jsonPath("$.content")
                                .isEmpty()
                )

                .andExpect(

                        jsonPath("$.totalElements")
                                .value(0)
                )

                .andExpect(

                        jsonPath("$.filteredTotal")
                                .value(0)
                );
    }

    // ==========================================
    // TC-13: AUTHENTICATED INCOME API
    // ==========================================

    @Test
    @DisplayName("TC-13: Allow authenticated income API access")
    void shouldAllowAuthenticatedIncomeApi()
            throws Exception {

        User user = createTestUser();

        authenticatedGet(
                "/incomes",
                user
        )

                .andExpect(

                        jsonPath("$")
                                .isArray()
                )

                .andExpect(

                        jsonPath("$")
                                .isEmpty()
                );
    }

    // ==========================================
    // TC-14: AUTHENTICATED BUDGET API
    // ==========================================

    @Test
    @DisplayName("TC-14: Allow authenticated budget API access")
    void shouldAllowAuthenticatedBudgetApi()
            throws Exception {

        User user = createTestUser();

        authenticatedMonthlyGet(
                "/budgets",
                user
        )

                .andExpect(

                        jsonPath("$")
                                .isArray()
                )

                .andExpect(

                        jsonPath("$")
                                .isEmpty()
                );
    }

    // ==========================================
    // TC-15: AUTHENTICATED ANALYTICS API
    // ==========================================

    @Test
    @DisplayName("TC-15: Allow authenticated analytics API access")
    void shouldAllowAuthenticatedAnalyticsApi()
            throws Exception {

        User user = createTestUser();

        authenticatedMonthlyGet(
                "/analytics",
                user
        )

                .andExpect(

                        jsonPath("$.totalIncome")
                                .value(0)
                )

                .andExpect(

                        jsonPath("$.totalExpenses")
                                .value(0)
                )

                .andExpect(

                        jsonPath("$.netSavings")
                                .value(0)
                )

                .andExpect(

                        jsonPath("$.financialStatus")
                                .value("NO_DATA")
                )

                .andExpect(

                        jsonPath("$.monthlyTrends")
                                .isArray()
                );
    }

    // ==========================================
    // TC-16: AUTHENTICATED SUMMARY API
    // ==========================================

    @Test
    @DisplayName("TC-16: Allow authenticated financial summary API access")
    void shouldAllowAuthenticatedSummaryApi()
            throws Exception {

        User user = createTestUser();

        authenticatedMonthlyGet(
                "/summary",
                user
        )

                .andExpect(

                        jsonPath("$.userName")
                                .value(TEST_USER_NAME)
                )

                .andExpect(

                        jsonPath("$.totalIncome")
                                .value(0)
                )

                .andExpect(

                        jsonPath("$.totalExpenses")
                                .value(0)
                )

                .andExpect(

                        jsonPath("$.totalTransactions")
                                .value(0)
                )

                .andExpect(

                        jsonPath("$.month")
                                .value(1)
                )

                .andExpect(

                        jsonPath("$.year")
                                .value(2098)
                )

                .andExpect(

                        jsonPath("$.password")
                                .doesNotExist()
                )

                .andExpect(

                        jsonPath("$.email")
                                .doesNotExist()
                );
    }

    // ==========================================
    // TC-17: AUTHENTICATED INSIGHTS API
    // ==========================================

    @Test
    @DisplayName("TC-17: Allow authenticated financial insights API access")
    void shouldAllowAuthenticatedInsightsApi()
            throws Exception {

        User user = createTestUser();

        authenticatedMonthlyGet(
                "/insights",
                user
        )

                .andExpect(

                        jsonPath("$.userName")
                                .value(TEST_USER_NAME)
                )

                .andExpect(

                        jsonPath("$.month")
                                .value(1)
                )

                .andExpect(

                        jsonPath("$.year")
                                .value(2098)
                )

                .andExpect(

                        jsonPath("$.healthScore.status")
                                .value("INSUFFICIENT_DATA")
                )

                .andExpect(

                        jsonPath("$.insights")
                                .isArray()
                )

                .andExpect(

                        jsonPath("$.totalInsights")
                                .value(1)
                )

                .andExpect(

                        jsonPath("$.password")
                                .doesNotExist()
                );
    }

    // ==========================================
    // TC-18: UPPERCASE EMAIL AUTHENTICATION
    // ==========================================

    @Test
    @DisplayName("TC-18: Authenticate uppercase email through HTTP Basic")
    void shouldAuthenticateUppercaseBasicEmail()
            throws Exception {

        User user = createTestUser();

        String uppercaseEmail = user

                .getEmail()

                .toUpperCase(Locale.ROOT);

        mockMvc.perform(

                        get(BASE_URL + "/summary")

                                .param(
                                        "month",
                                        TEST_MONTH
                                )

                                .param(
                                        "year",
                                        TEST_YEAR
                                )

                                .with(

                                        httpBasic(

                                                uppercaseEmail,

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

                        jsonPath("$.userName")
                                .value(TEST_USER_NAME)
                );
    }

    // ==========================================
    // TC-19: STATELESS API AUTHENTICATION
    // ==========================================

    @Test
    @DisplayName("TC-19: Require independent authentication for every API request")
    void shouldKeepApiAuthenticationStateless()
            throws Exception {

        User user = createTestUser();

        MvcResult firstResult = authenticatedGet(

                "/expenses",

                user

        ).andReturn();

        assertNull(

                firstResult.getRequest()
                        .getSession(false),

                "Successful API authentication must not create a session"
        );

        assertNull(

                firstResult.getResponse()
                        .getCookie("JSESSIONID"),

                "REST API must not issue a login session cookie"
        );

        // A subsequent request without credentials must fail.

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/expenses")
                )
        );

        // A new request with valid credentials must succeed.

        MvcResult secondResult = authenticatedGet(

                "/incomes",

                user

        ).andReturn();

        assertNull(

                secondResult.getRequest()
                        .getSession(false)
        );

        // Invalid credentials must not inherit earlier authentication.

        assertUnauthorized(

                mockMvc.perform(

                        get(BASE_URL + "/incomes")

                                .with(

                                        httpBasic(

                                                user.getEmail(),

                                                "InvalidPassword"
                                        )
                                )
                )
        );
    }

    // ==========================================
    // TC-20: WEB AND API SECURITY SEPARATION
    // ==========================================

    @Test
    @DisplayName("TC-20: Keep web sessions separate from REST API authentication")
    void shouldSeparateWebAndApiAuthentication()
            throws Exception {

        User user = createTestUser();

        // Authenticate through actual web form login.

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

                .andExpect(
                        redirectedUrl("/")
                )

                .andExpect(

                        authenticated()

                                .withUsername(
                                        user.getEmail()
                                )
                )

                .andReturn();

        MockHttpSession webSession =

                (MockHttpSession) loginResult

                        .getRequest()

                        .getSession(false);

        assertNotNull(webSession);

        // Web session must authorize the web dashboard.

        mockMvc.perform(

                        get("/")

                                .session(webSession)
                )

                .andExpect(status().isOk())

                .andExpect(view().name("index"))

                .andExpect(

                        authenticated()

                                .withUsername(
                                        user.getEmail()
                                )
                );

        // Web session alone must not authorize REST APIs.

        // Do not use unauthenticated() here because its
        // matcher can inspect the existing web session.

        mockMvc.perform(

                        get(BASE_URL + "/expenses")

                                .session(webSession)
                )

                .andExpect(status().isUnauthorized())

                .andExpect(

                        header().string(

                                HttpHeaders.WWW_AUTHENTICATE,

                                AUTHENTICATION_REALM
                        )
                )

                .andExpect(

                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )

                .andExpect(

                        jsonPath("$.status")
                                .value(401)
                )

                .andExpect(

                        jsonPath("$.message")
                                .value(AUTHENTICATION_MESSAGE)
                );

        // Valid HTTP Basic credentials authorize REST APIs.

        authenticatedGet(
                "/expenses",
                user
        );

        // HTTP Basic alone must not authorize web routes.

        mockMvc.perform(

                        get("/")

                                .with(

                                        httpBasic(

                                                user.getEmail(),

                                                TEST_PASSWORD
                                        )
                                )
                )

                .andExpect(
                        status().is3xxRedirection()
                )

                .andExpect(result -> {

                    String location = result

                            .getResponse()

                            .getRedirectedUrl();

                    assertNotNull(location);

                    assertTrue(

                            location.equals("/login")

                                    || location.endsWith("/login"),

                            "Expected web login redirect"
                    );
                })

                .andExpect(unauthenticated());

        // Original web session should remain usable.

        mockMvc.perform(

                        get("/")

                                .session(webSession)
                )

                .andExpect(status().isOk())

                .andExpect(

                        authenticated()

                                .withUsername(
                                        user.getEmail()
                                )
                );
    }

    // ==========================================
    // HELPER: UNAUTHORIZED API RESPONSE
    // ==========================================

    private ResultActions assertUnauthorized(

            ResultActions resultActions

    ) throws Exception {

        return resultActions

                .andExpect(
                        status().isUnauthorized()
                )

                .andExpect(

                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )

                .andExpect(

                        header().string(

                                HttpHeaders.WWW_AUTHENTICATE,

                                AUTHENTICATION_REALM
                        )
                )

                .andExpect(

                        header().doesNotExist(
                                HttpHeaders.LOCATION
                        )
                )

                .andExpect(

                        jsonPath("$.status")
                                .value(401)
                )

                .andExpect(

                        jsonPath("$.error")
                                .value("Unauthorized")
                )

                .andExpect(

                        jsonPath("$.message")
                                .value(AUTHENTICATION_MESSAGE)
                )

                .andExpect(unauthenticated());
    }

    // ==========================================
    // HELPER: AUTHENTICATED GET REQUEST
    // ==========================================

    private ResultActions authenticatedGet(

            String path,

            User user

    ) throws Exception {

        return mockMvc.perform(

                        get(BASE_URL + path)

                                .accept(
                                        MediaType.APPLICATION_JSON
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

                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                );
    }

    // ==========================================
    // HELPER: AUTHENTICATED MONTHLY GET
    // ==========================================

    private ResultActions authenticatedMonthlyGet(

            String path,

            User user

    ) throws Exception {

        return mockMvc.perform(

                        get(BASE_URL + path)

                                .param(

                                        "month",

                                        TEST_MONTH
                                )

                                .param(

                                        "year",

                                        TEST_YEAR
                                )

                                .accept(
                                        MediaType.APPLICATION_JSON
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

                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                );
    }

    // ==========================================
    // HELPER: CREATE ISOLATED TEST USER
    // ==========================================

    private User createTestUser() {

        User user = new User();

        user.setName(TEST_USER_NAME);

        user.setEmail(

                "api-security-"

                        + UUID.randomUUID()

                        + "@fintrack.example"
        );

        user.setPassword(

                passwordEncoder.encode(
                        TEST_PASSWORD
                )
        );

        user.setRole("ROLE_USER");

        testUser = userRepository.saveAndFlush(user);

        assertNotNull(
                testUser.getId()
        );

        assertNotEquals(

                TEST_PASSWORD,

                testUser.getPassword()
        );

        return testUser;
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

            String databaseUrl = connection

                    .getMetaData()

                    .getURL();

            assertNotNull(databaseUrl);

            assertTrue(

                    databaseUrl.startsWith(
                            "jdbc:h2:mem:fintrack_api_security_test"
                    ),

                    "Unsafe database configuration: "
                            + databaseUrl
            );
        }
    }
}
