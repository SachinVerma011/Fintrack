package com.expensetracker.security;

import com.expensetracker.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class PasswordSessionFilter
        extends OncePerRequestFilter {

    private final UserRepository users;

    public PasswordSessionFilter(UserRepository users) {

        this.users = users;
    }

    public static String fingerprint(String encodedPassword) {

        try {

            byte[] digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(encodedPassword.getBytes(
                            StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 unavailable.", exception);
        }
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication instanceof AnonymousAuthenticationToken) {

            chain.doFilter(request, response);
            return;
        }

        if (!(authentication.getPrincipal()
                instanceof FinTrackPrincipal principal)) {

            reject(request, response, authentication);
            return;
        }

        boolean valid =
                users.findByEmail(authentication.getName())
                    .map(user -> {

                        String current =
                                fingerprint(user.getPassword());

                        return MessageDigest.isEqual(
                                principal.getPasswordFingerprint()
                                    .getBytes(StandardCharsets.UTF_8),
                                current.getBytes(
                                    StandardCharsets.UTF_8));

                    })
                    .orElse(false);

        if (!valid) {

            reject(request, response, authentication);
            return;
        }

        chain.doFilter(request, response);
    }

    private void reject(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication)
            throws IOException {

        new SecurityContextLogoutHandler()
                .logout(request, response, authentication);

        response.setHeader("Cache-Control", "no-store");

        response.sendRedirect(
                request.getContextPath()
                        + "/login?sessionExpired");
    }
}