package com.expensetracker.controller;

import com.expensetracker.service.AsyncAuthenticationService;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class ForgotPasswordController {

    private static final String RESULT =
            "redirect:/login?resetRequested";

    private final AsyncAuthenticationService authentication;

    public ForgotPasswordController(
            AsyncAuthenticationService authentication) {

        this.authentication = authentication;
    }

    @GetMapping("/forgot-password")
    public String page(HttpServletResponse response) {

        protectResponse(response);

        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String requestReset(
            @RequestParam(defaultValue = "") String email,
            HttpServletResponse response) {

        protectResponse(response);

        authentication.requestPasswordReset(email);

        // Same response regardless of account existence,
        // delivery outcome or queue saturation.

        return RESULT;
    }

    private void protectResponse(
            HttpServletResponse response) {

        response.setHeader(
                "Cache-Control", "no-store");

        response.setHeader(
                "Referrer-Policy", "no-referrer");

        response.setHeader(
                "X-Robots-Tag", "noindex, nofollow");
    }
}