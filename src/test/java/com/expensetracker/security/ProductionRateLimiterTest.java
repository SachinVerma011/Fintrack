package com.expensetracker.security;

import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class ProductionRateLimiterTest {

    private static final Duration WINDOW =
            Duration.ofMinutes(1);

    @Test
    void allowsFirstRequest() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(100);

        assertTrue(limiter.allow("client", 3, WINDOW));
    }

    @Test
    void allowsRequestsUpToLimit() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(100);

        for (int i = 0; i < 3; i++) {
            assertTrue(limiter.allow("client", 3, WINDOW));
        }
    }

    @Test
    void rejectsExcessRequests() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(100);

        assertTrue(limiter.allow("client", 1, WINDOW));
        assertFalse(limiter.allow("client", 1, WINDOW));
    }

    @Test
    void separatesDifferentClients() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(100);

        assertTrue(limiter.allow("client-a", 1, WINDOW));
        assertTrue(limiter.allow("client-b", 1, WINDOW));
    }

    @Test
    void separatesDifferentOperations() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(100);

        assertTrue(limiter.allow("login:a", 1, WINDOW));
        assertTrue(limiter.allow("register:a", 1, WINDOW));
    }

    @Test
    void resetsAfterWindowExpires() {

        AtomicLong clock = new AtomicLong(0);

        RequestRateLimiter limiter =
                new RequestRateLimiter(100, clock::get);

        assertTrue(limiter.allow("a", 1, WINDOW));
        assertFalse(limiter.allow("a", 1, WINDOW));

        clock.addAndGet(WINDOW.toNanos());

        assertTrue(limiter.allow("a", 1, WINDOW));
    }

    @Test
    void rejectsInvalidLimit() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(100);

        assertThrows(
                IllegalArgumentException.class,
                () -> limiter.allow("a", 0, WINDOW));
    }

    @Test
    void rejectsInvalidWindow() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(100);

        assertThrows(
                IllegalArgumentException.class,
                () -> limiter.allow(
                        "a", 1, Duration.ZERO));
    }

    @Test
    void preventsUnboundedStorage() {

        RequestRateLimiter limiter =
                new RequestRateLimiter(2);

        assertTrue(limiter.allow("a", 1, WINDOW));
        assertTrue(limiter.allow("b", 1, WINDOW));
        assertFalse(limiter.allow("c", 1, WINDOW));

        assertEquals(2, limiter.size());
    }

    @Test
    void reclaimsExpiredEntries() {

        AtomicLong clock = new AtomicLong(0);

        RequestRateLimiter limiter =
                new RequestRateLimiter(1, clock::get);

        assertTrue(limiter.allow("a", 1, WINDOW));

        clock.addAndGet(WINDOW.toNanos());

        assertTrue(limiter.allow("b", 1, WINDOW));
        assertEquals(1, limiter.size());
    }

    @Test
    void rejectsExcessLoginRequests() throws Exception {

        ProductionRateLimitFilter filter =
                new ProductionRateLimitFilter(
                        new RequestRateLimiter(100));

        for (int i = 0; i < 10; i++) {

            MockHttpServletResponse response =
                    execute(filter, "POST", "/login");

            assertEquals(200, response.getStatus());
        }

        MockHttpServletResponse response =
                execute(filter, "POST", "/login");

        assertEquals(429, response.getStatus());
        assertEquals("60",
                response.getHeader("Retry-After"));
    }

    @Test
    void rejectsExcessRegistrationRequests()
            throws Exception {

        ProductionRateLimitFilter filter =
                new ProductionRateLimitFilter(
                        new RequestRateLimiter(100));

        for (int i = 0; i < 5; i++) {

            MockHttpServletResponse response =
                    execute(filter, "POST", "/register");

            assertEquals(200, response.getStatus());
        }

        MockHttpServletResponse response =
                execute(filter, "POST", "/register");

        assertEquals(429, response.getStatus());
        assertEquals("600",
                response.getHeader("Retry-After"));
    }

    private MockHttpServletResponse execute(
            ProductionRateLimitFilter filter,
            String method,
            String path) throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest(method, path);

        request.setServletPath(path);
        request.setRemoteAddr("192.0.2.10");

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        filter.doFilter(
                request,
                response,
                new MockFilterChain());

        return response;
    }
}