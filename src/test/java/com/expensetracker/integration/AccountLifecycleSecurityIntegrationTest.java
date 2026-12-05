package com.expensetracker.integration;

import com.expensetracker.entity.User;
import com.expensetracker.entity.AccountToken;
import com.expensetracker.entity.AccountTokenType;

import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.AccountTokenRepository;

import com.expensetracker.service.AccountTokenService;
import com.expensetracker.service.EmailVerificationService;
import com.expensetracker.service.PasswordRecoveryService;
import com.expensetracker.service.PasswordResetService;

import com.expensetracker.security.SecureTokenGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.mock.web.MockHttpSession;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;

import java.time.Instant;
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
        "spring.datasource.url=jdbc:h2:mem:fintrack_auth_security;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "fintrack.security.hardening.enabled=true",
        "fintrack.email.verification-required=true",
        "FINTRACK_EMAIL_ENABLED=false"
    }
)
@ActiveProfiles("test")
class AccountLifecycleSecurityIntegrationTest {

    private static final String OLD_PASSWORD =
            "OldSecurePassword123";

    private static final String NEW_PASSWORD =
            "NewSecurePassword456";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private UserRepository users;

    @Autowired
    private AccountTokenRepository repository;

    @Autowired
    private AccountTokenService tokens;

    @Autowired
    private EmailVerificationService verification;

    @Autowired
    private PasswordRecoveryService recovery;

    @Autowired
    private PasswordResetService reset;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private SecureTokenGenerator generator;

    private MockMvc mvc;

    private String email;

    private String clientIp;

    @BeforeEach
    void setup() throws Exception {

        try (var connection = dataSource.getConnection()) {

            assertTrue(
                connection.getMetaData()
                    .getURL()
                    .startsWith("jdbc:h2:mem:"),
                "Integration tests require an in-memory database.");
        }

        mvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        email = UUID.randomUUID() + "@example.com";

        clientIp = "2001:db8:" +
                UUID.randomUUID().toString()
                    .substring(0, 4) + ":" +
                UUID.randomUUID().toString()
                    .substring(0, 4) + "::1";
    }

    private User createUser(boolean verified) {

        User user = new User();

        user.setName("Integration Test User");
        user.setEmail(email);
        user.setPassword(encoder.encode(OLD_PASSWORD));
        user.setRole("ROLE_USER");
        user.setEmailVerified(verified);

        return users.saveAndFlush(user);
    }

    private MockHttpSession login(String password)
            throws Exception {

        var result = mvc.perform(
                post("/login")
                    .with(csrf())
                    .with(request -> {
                        request.setRemoteAddr(clientIp);
                        return request;
                    })
                    .param("email", email)
                    .param("password", password))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated())
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) result
                    .getRequest().getSession(false);

        assertNotNull(session);

        return session;
    }

    private void rejectedLogin(String password)
            throws Exception {

        mvc.perform(
                post("/login")
                    .with(csrf())
                    .with(request -> {
                        request.setRemoteAddr(clientIp);
                        return request;
                    })
                    .param("email", email)
                    .param("password", password))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    private String resetToken() {

        return recovery.requestResetToken(email)
                .orElseThrow();
    }

    @Test
    void unverifiedAccountCannotLogin()
            throws Exception {

        createUser(false);

        rejectedLogin(OLD_PASSWORD);
    }

    @Test
    void verifiedAccountCanLogin()
            throws Exception {

        createUser(true);

        assertNotNull(login(OLD_PASSWORD));
    }

    @Test
    void activationPageDoesNotConsumeToken()
            throws Exception {

        User user = createUser(false);

        String token =
                verification.createVerificationToken(user);

        mvc.perform(
                get("/verify-email")
                    .param("token", token))

                .andExpect(status().isOk())
                .andExpect(view().name("verify-email"))
                .andExpect(model().attribute(
                    "validToken", true));

        assertTrue(
                verification.isValidToken(token));

        assertFalse(
                users.findByEmail(email)
                    .orElseThrow().isEmailVerified());
    }

    @Test
    void secureActivationReplacesInitialPassword()
            throws Exception {

        User user = createUser(false);

        String token =
                verification.createVerificationToken(user);

        mvc.perform(
                post("/verify-email")
                    .with(csrf())
                    .with(request -> {
                        request.setRemoteAddr(clientIp);
                        return request;
                    })
                    .param("token", token)
                    .param("name", "Verified User")
                    .param("password", NEW_PASSWORD)
                    .param("confirmPassword", NEW_PASSWORD))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                    "/login?verified"));

        User activated =
                users.findByEmail(email).orElseThrow();

        assertTrue(activated.isEmailVerified());

        assertEquals(
                "Verified User", activated.getName());

        assertTrue(encoder.matches(
                NEW_PASSWORD, activated.getPassword()));

        assertFalse(encoder.matches(
                OLD_PASSWORD, activated.getPassword()));

        assertFalse(
                verification.isValidToken(token));

        rejectedLogin(OLD_PASSWORD);

        login(NEW_PASSWORD);
    }

    @Test
    void verificationTokenCannotResetPassword() {

        User user = createUser(true);

        String token = tokens.issueToken(
                user,
                AccountTokenType.EMAIL_VERIFICATION);

        assertFalse(reset.resetPassword(
                token, NEW_PASSWORD, NEW_PASSWORD));

        assertTrue(encoder.matches(
                OLD_PASSWORD,
                users.findByEmail(email)
                    .orElseThrow().getPassword()));
    }

    @Test
    void resetPageDoesNotConsumeToken()
            throws Exception {

        createUser(true);

        String token = resetToken();

        mvc.perform(
                get("/reset-password")
                    .param("token", token))

                .andExpect(status().isOk())
                .andExpect(view().name("reset-password"))
                .andExpect(model().attribute(
                    "validToken", true))
                .andExpect(header().string(
                    "Referrer-Policy", "no-referrer"));

        assertTrue(
                recovery.isValidResetToken(token));
    }

    @Test
    void resetWithoutCsrfIsRejected()
            throws Exception {

        createUser(true);

        String token = resetToken();

        mvc.perform(
                post("/reset-password")
                    .param("token", token)
                    .param("password", NEW_PASSWORD)
                    .param("confirmPassword", NEW_PASSWORD))

                .andExpect(status().isForbidden());

        assertTrue(
                recovery.isValidResetToken(token));
    }

    @Test
    void expiredResetTokenIsRejected() {

        User user = createUser(true);

        String raw = generator.generate();

        Instant now = Instant.now();

        repository.saveAndFlush(
                new AccountToken(
                    user,
                    generator.hash(raw),
                    AccountTokenType.PASSWORD_RESET,
                    now.minusSeconds(1800),
                    now.minusSeconds(900)));

        assertFalse(
                recovery.isValidResetToken(raw));

        assertFalse(reset.resetPassword(
                raw, NEW_PASSWORD, NEW_PASSWORD));

        assertTrue(encoder.matches(
                OLD_PASSWORD,
                users.findByEmail(email)
                    .orElseThrow().getPassword()));
    }

    @Test
    void successfulResetRejectsOldPassword()
            throws Exception {

        createUser(true);

        String token = resetToken();

        mvc.perform(
                post("/reset-password")
                    .with(csrf())
                    .with(request -> {
                        request.setRemoteAddr(clientIp);
                        return request;
                    })
                    .param("token", token)
                    .param("password", NEW_PASSWORD)
                    .param("confirmPassword", NEW_PASSWORD))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                    "/login?passwordReset"))
                .andExpect(unauthenticated());

        rejectedLogin(OLD_PASSWORD);

        login(NEW_PASSWORD);
    }

    @Test
    void resetTokenCannotBeReused() {

        createUser(true);

        String token = resetToken();

        assertTrue(reset.resetPassword(
                token, NEW_PASSWORD, NEW_PASSWORD));

        assertFalse(reset.resetPassword(
                token, OLD_PASSWORD, OLD_PASSWORD));

        assertFalse(
                recovery.isValidResetToken(token));
    }

    @Test
    void passwordMismatchDoesNotConsumeToken() {

        createUser(true);

        String token = resetToken();

        assertThrows(
                IllegalArgumentException.class,
                () -> reset.resetPassword(
                    token, NEW_PASSWORD, OLD_PASSWORD));

        assertTrue(
                recovery.isValidResetToken(token));
    }

    @Test
    void recoveryCooldownPreventsRepeatedTokenIssuance() {

        createUser(true);

        String token = resetToken();

        assertTrue(
                recovery.requestResetToken(email)
                    .isEmpty());

        assertTrue(
                recovery.isValidResetToken(token));
    }

    @Test
    void unknownAndUnverifiedAccountsCannotObtainResetTokens() {

        assertTrue(
                recovery.requestResetToken(email)
                    .isEmpty());

        createUser(false);

        assertTrue(
                recovery.requestResetToken(email)
                    .isEmpty());
    }

    @Test
    void passwordResetInvalidatesTwoExistingSessions()
            throws Exception {

        createUser(true);

        MockHttpSession first =
                login(OLD_PASSWORD);

        MockHttpSession second =
                login(OLD_PASSWORD);

        assertNotEquals(
                first.getId(), second.getId());

        mvc.perform(
                get("/").session(first))
                .andExpect(status().isOk());

        mvc.perform(
                get("/").session(second))
                .andExpect(status().isOk());

        String token = resetToken();

        assertTrue(reset.resetPassword(
                token, NEW_PASSWORD, NEW_PASSWORD));

        mvc.perform(
                get("/").session(first))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                    "/login?sessionExpired"));

        mvc.perform(
                get("/").session(second))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                    "/login?sessionExpired"));

        assertTrue(first.isInvalid());
        assertTrue(second.isInvalid());

        MockHttpSession fresh =
                login(NEW_PASSWORD);

        mvc.perform(
                get("/").session(fresh))
                .andExpect(status().isOk());
    }

    @Test
    void forgotPasswordEndpointEnforcesRateLimit()
            throws Exception {

        for (int i = 0; i < 3; i++) {

            mvc.perform(
                    post("/forgot-password")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr(clientIp);
                            return request;
                        })
                        .param("email", email))

                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl(
                        "/login?resetRequested"));
        }

        mvc.perform(
                post("/forgot-password")
                    .with(csrf())
                    .with(request -> {
                        request.setRemoteAddr(clientIp);
                        return request;
                    })
                    .param("email", email))

                .andExpect(status().is(429))
                .andExpect(header().string(
                    "Retry-After", "900"));
    }
}