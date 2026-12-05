package com.expensetracker.integration;

import com.expensetracker.entity.User;
import com.expensetracker.entity.AccountTokenType;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.repository.AccountTokenRepository;
import com.expensetracker.service.ResendEmailService;
import com.expensetracker.service.AuthenticationTaskExecutor;
import com.expensetracker.security.SecureTokenGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.sql.DataSource;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.mockito.ArgumentCaptor;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {
        "spring.datasource.url=jdbc:h2:mem:fintrack_async_e2e;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "fintrack.security.hardening.enabled=true",
        "fintrack.email.verification-required=true",
        "FINTRACK_EMAIL_ENABLED=false",
        "FINTRACK_PUBLIC_BASE_URL=https://fintrack.example"
    }
)
@ActiveProfiles("test")
class AsyncAccountLifecycleIntegrationTest {

    private static final String INITIAL_PASSWORD =
            "InitialPassword123";

    private static final String FINAL_PASSWORD =
            "ActivatedPassword456";

    private static final String RESET_PASSWORD =
            "RecoveredPassword789";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private UserRepository users;

    @Autowired
    private AccountTokenRepository tokens;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private SecureTokenGenerator generator;

    @Autowired
    private AuthenticationTaskExecutor executor;

    @MockitoBean
    private ResendEmailService emailService;

    private MockMvc mvc;
    private String email;
    private String clientIp;

    @BeforeEach
    void setup() throws Exception {

        try (var connection = dataSource.getConnection()) {

            assertTrue(connection.getMetaData()
                    .getURL().startsWith("jdbc:h2:mem:"));
        }

        mvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        email = UUID.randomUUID() + "@example.com";

        clientIp = "2001:db8:"
                + UUID.randomUUID().toString().substring(0, 4)
                + ":"
                + UUID.randomUUID().toString().substring(0, 4)
                + "::1";

        when(emailService.isEnabled()).thenReturn(true);
    }

    @AfterEach
    void finishBackgroundTasks() throws Exception {

        awaitIdle();
    }

    private void awaitIdle() throws Exception {

        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(15);

        int stableChecks = 0;

        while (System.nanoTime() < deadline) {

            if (executor.getActiveTaskCount() == 0
                    && executor.getQueuedTaskCount() == 0) {

                stableChecks++;

                if (stableChecks >= 5) {
                    return;
                }

            } else {
                stableChecks = 0;
            }

            Thread.sleep(20);
        }

        fail("Authentication background tasks did not finish.");
    }

    private void register() throws Exception {

        mvc.perform(post("/register")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .param("name", "Integration User")
                .param("email", email)
                .param("password", INITIAL_PASSWORD)
                .param("confirmPassword", INITIAL_PASSWORD))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                        "/login?verificationPending"));
    }

    private String verificationToken() throws Exception {

        ArgumentCaptor<String> link =
                ArgumentCaptor.forClass(String.class);

        verify(emailService, timeout(15000))
                .sendVerificationEmail(eq(email), link.capture());

        awaitIdle();

        return extractToken(
                link.getValue(), "/verify-email");
    }

    private String extractToken(
            String link, String path) {

        var uri = java.net.URI.create(link);

        assertEquals("https", uri.getScheme());
        assertEquals("fintrack.example", uri.getHost());
        assertEquals(path, uri.getPath());

        assertNotNull(uri.getQuery());
        assertTrue(uri.getQuery().startsWith("token="));

        String token = uri.getQuery().substring(6);

        assertTrue(generator.isValidFormat(token));

        return token;
    }

    private User currentUser() {

        return users.findByEmail(email).orElseThrow();
    }

    private User createUser(boolean verified) {

        User user = new User();

        user.setName("Integration User");
        user.setEmail(email);
        user.setPassword(encoder.encode(FINAL_PASSWORD));
        user.setRole("ROLE_USER");
        user.setEmailVerified(verified);

        return users.saveAndFlush(user);
    }

    private void activate(String token) throws Exception {

        mvc.perform(post("/verify-email")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .param("token", token)
                .param("name", "Activated User")
                .param("password", FINAL_PASSWORD)
                .param("confirmPassword", FINAL_PASSWORD))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?verified"));
    }

    private void login(String password, boolean success)
            throws Exception {

        var result = mvc.perform(post("/login")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .param("email", email)
                .param("password", password));

        if (success) {

            result.andExpect(redirectedUrl("/"))
                    .andExpect(authenticated());

        } else {

            result.andExpect(redirectedUrl("/login?error"))
                    .andExpect(unauthenticated());
        }
    }

    private void forgotPassword() throws Exception {

        mvc.perform(post("/forgot-password")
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

    private void resendVerification() throws Exception {

        mvc.perform(post("/resend-verification")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .param("email", email))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                        "/login?verificationResent"));
    }

    @Test
    void registrationCreatesUnverifiedAccountAndHashedToken()
            throws Exception {

        register();

        String raw = verificationToken();

        User user = currentUser();

        assertFalse(user.isEmailVerified());

        assertFalse(encoder.matches(
                INITIAL_PASSWORD, user.getPassword()));

        var stored = tokens.findByTokenHashAndTokenType(
                generator.hash(raw),
                AccountTokenType.EMAIL_VERIFICATION)
                .orElseThrow();

        assertNotEquals(raw, stored.getTokenHash());

        assertFalse(stored.isUsed());

        assertTrue(stored.isValid(
                Instant.now().truncatedTo(ChronoUnit.MICROS)));
    }

    @Test
    void registrationActivationAndLoginWorkEndToEnd()
            throws Exception {

        register();

        String raw = verificationToken();

        login(INITIAL_PASSWORD, false);

        activate(raw);

        User user = currentUser();

        assertTrue(user.isEmailVerified());

        assertEquals("Activated User", user.getName());

        assertTrue(encoder.matches(
                FINAL_PASSWORD, user.getPassword()));

        assertTrue(tokens.findByTokenHashAndTokenType(
                generator.hash(raw),
                AccountTokenType.EMAIL_VERIFICATION)
                .isEmpty());

        login(INITIAL_PASSWORD, false);

        login(FINAL_PASSWORD, true);
    }

    @Test
    void forgotPasswordAndResetWorkEndToEnd()
            throws Exception {

        createUser(true);

        forgotPassword();

        ArgumentCaptor<String> link =
                ArgumentCaptor.forClass(String.class);

        verify(emailService, timeout(15000))
                .sendPasswordResetEmail(eq(email), link.capture());

        awaitIdle();

        String raw = extractToken(
                link.getValue(), "/reset-password");

        mvc.perform(post("/reset-password")
                .with(csrf())
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .param("token", raw)
                .param("password", RESET_PASSWORD)
                .param("confirmPassword", RESET_PASSWORD))

                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                        "/login?passwordReset"));

        login(FINAL_PASSWORD, false);

        login(RESET_PASSWORD, true);

        assertTrue(tokens.findByTokenHashAndTokenType(
                generator.hash(raw),
                AccountTokenType.PASSWORD_RESET)
                .isEmpty());
    }

    @Test
    void unknownAccountGetsGenericResponsesWithoutEmail()
            throws Exception {

        assertTrue(users.findByEmail(email).isEmpty());

        forgotPassword();

        resendVerification();

        awaitIdle();

        verify(emailService, never())
                .sendPasswordResetEmail(
                        anyString(), anyString());

        verify(emailService, never())
                .sendVerificationEmail(
                        anyString(), anyString());

        assertTrue(users.findByEmail(email).isEmpty());
    }

    @Test
    void resendCreatesTokenAndEnforcesCooldown()
            throws Exception {

        createUser(false);

        resendVerification();

        String raw = verificationToken();

        resendVerification();

        awaitIdle();

        verify(emailService, times(1))
                .sendVerificationEmail(
                        eq(email), anyString());

        assertTrue(tokens.findByTokenHashAndTokenType(
                generator.hash(raw),
                AccountTokenType.EMAIL_VERIFICATION)
                .isPresent());

        assertFalse(currentUser().isEmailVerified());
    }

    @Test
    void duplicateRegistrationDoesNotReplaceAccount()
            throws Exception {

        register();

        String raw = verificationToken();

        User original = currentUser();

        Long originalId = original.getId();

        String originalHash = original.getPassword();

        register();

        awaitIdle();

        User unchanged = currentUser();

        assertEquals(originalId, unchanged.getId());

        assertEquals(originalHash, unchanged.getPassword());

        assertFalse(unchanged.isEmailVerified());

        verify(emailService, times(1))
                .sendVerificationEmail(
                        eq(email), anyString());

        assertTrue(tokens.findByTokenHashAndTokenType(
                generator.hash(raw),
                AccountTokenType.EMAIL_VERIFICATION)
                .isPresent());
    }
}