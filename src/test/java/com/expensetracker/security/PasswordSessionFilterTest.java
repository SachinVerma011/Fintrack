package com.expensetracker.security;

import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordSessionFilterTest {

    private UserRepository users;
    private PasswordSessionFilter filter;
    private FilterChain chain;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    private User user;

    private static final String EMAIL = "test@example.com";

    @BeforeEach
    void setup() {

        SecurityContextHolder.clearContext();

        users = mock(UserRepository.class);
        filter = new PasswordSessionFilter(users);
        chain = mock(FilterChain.class);

        request = new MockHttpServletRequest(
                "GET", "/");

        response = new MockHttpServletResponse();

        user = new User();
        user.setEmail(EMAIL);
        user.setPassword("old-password-hash");
    }

    @AfterEach
    void cleanup() {

        SecurityContextHolder.clearContext();
    }

    private MockHttpSession authenticate() {

        FinTrackPrincipal principal =
                new FinTrackPrincipal(
                        EMAIL,
                        "old-password-hash",
                        "ROLE_USER",
                        true);

        principal.eraseCredentials();

        var authentication =
                UsernamePasswordAuthenticationToken
                    .authenticated(
                        principal,
                        null,
                        principal.getAuthorities());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        MockHttpSession session =
                new MockHttpSession();

        request.setSession(session);

        return session;
    }

    @Test
    void permitsUnauthenticatedRequest() throws Exception {

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(users);
    }

    @Test
    void permitsUnchangedPasswordSession() throws Exception {

        authenticate();

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void rejectsSessionAfterPasswordChange() throws Exception {

        MockHttpSession session = authenticate();

        user.setPassword("new-password-hash");

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        filter.doFilter(request, response, chain);

        assertTrue(session.isInvalid());

        assertEquals(
                "/login?sessionExpired",
                response.getRedirectedUrl());

        verifyNoInteractions(chain);
    }

    @Test
    void rejectsDeletedAccount() throws Exception {

        MockHttpSession session = authenticate();

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        filter.doFilter(request, response, chain);

        assertTrue(session.isInvalid());

        verifyNoInteractions(chain);
    }

    @Test
    void clearsAuthenticationOnRejection() throws Exception {

        authenticate();

        when(users.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        filter.doFilter(request, response, chain);

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication());
    }

    @Test
    void fingerprintSurvivesCredentialErasure() {

        FinTrackPrincipal principal =
                new FinTrackPrincipal(
                        EMAIL,
                        "encoded-password",
                        "ROLE_USER",
                        true);

        String original =
                principal.getPasswordFingerprint();

        principal.eraseCredentials();

        assertNull(principal.getPassword());

        assertEquals(
                original,
                principal.getPasswordFingerprint());
    }

    @Test
    void differentHashesProduceDifferentFingerprints() {

        assertNotEquals(
                PasswordSessionFilter.fingerprint("hash-one"),
                PasswordSessionFilter.fingerprint("hash-two"));
    }

    @Test
    void rejectsUnexpectedPrincipal() throws Exception {

        var authentication =
                UsernamePasswordAuthenticationToken
                    .authenticated(
                        EMAIL,
                        null,
                        java.util.List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        MockHttpSession session =
                new MockHttpSession();

        request.setSession(session);

        filter.doFilter(request, response, chain);

        assertTrue(session.isInvalid());

        verifyNoInteractions(chain, users);
    }
}