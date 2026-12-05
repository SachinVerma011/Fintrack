package com.expensetracker.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

public final class ProductionRateLimitFilter
        extends OncePerRequestFilter {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    ProductionRateLimitFilter.class);

    private final RequestRateLimiter limiter;

    public ProductionRateLimitFilter(
            RequestRateLimiter limiter) {

        this.limiter = limiter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        String path = request.getServletPath();

        if (path == null || path.isEmpty()) {

            path = request.getRequestURI()
                    .substring(
                            request.getContextPath().length());
        }

        String method = request.getMethod();

        String client = request.getRemoteAddr();

        String scope;
        int limit;
        Duration window;

        if ("POST".equals(method) &&
                "/login".equals(path)) {

            scope = "login";
            limit = 10;
            window = Duration.ofMinutes(1);

        } else if ("POST".equals(method) &&
                "/register".equals(path)) {

            scope = "register";
            limit = 5;
            window = Duration.ofMinutes(10);

        } else if ("POST".equals(method) &&
                "/resend-verification".equals(path)) {

            scope = "resend-verification";
            limit = 3;
            window = Duration.ofMinutes(15);

        } else if ("POST".equals(method) &&
                "/verify-email".equals(path)) {

            scope = "verify-email";
            limit = 10;
            window = Duration.ofMinutes(5);

        } else if ("POST".equals(method) &&
                "/forgot-password".equals(path)) {

            scope = "forgot-password";
            limit = 3;
            window = Duration.ofMinutes(15);

        } else if ("POST".equals(method) &&
                "/reset-password".equals(path)) {

            scope = "reset-password";
            limit = 10;
            window = Duration.ofMinutes(5);

        } else if (path.startsWith("/api/v1/")) {

            scope = "api";
            limit = 120;
            window = Duration.ofMinutes(1);

        } else {

            chain.doFilter(request, response);
            return;
        }

        if (!limiter.allow(
                scope + ":" + client,
                limit,
                window)) {

            logger.debug(
                    "Security rate limit exceeded: {}",
                    scope);

            response.setStatus(429);

            response.setHeader(
                    "Retry-After",
                    Long.toString(window.toSeconds()));

            response.setHeader(
                    "Cache-Control", "no-store");

            response.setCharacterEncoding("UTF-8");

            if ("api".equals(scope)) {

                response.setContentType(
                        "application/json");

                response.getWriter().write(
                        "{\"status\":429,"
                        + "\"error\":\"Too Many Requests\","
                        + "\"message\":\"Please try again later.\"}");

            } else {

                response.setContentType(
                        "text/plain");

                response.getWriter().write(
                        "Too many requests. Please try again later.");
            }

            return;
        }

        chain.doFilter(request, response);
    }
}