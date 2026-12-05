package com.expensetracker.controller;

import com.expensetracker.service.AsyncAuthenticationService;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class ResendVerificationController {

    private final AsyncAuthenticationService authentication;

    public ResendVerificationController(
            AsyncAuthenticationService authentication) {

        this.authentication = authentication;
    }

    @GetMapping("/resend-verification")
    public String page(HttpServletResponse response) {

        protectResponse(response);

        return "resend-verification";
    }

    @PostMapping("/resend-verification")
    public String resend(
            @RequestParam(defaultValue = "") String email,
            HttpServletResponse response) {

        protectResponse(response);

        authentication.resendVerification(email);

        return "redirect:/login?verificationResent";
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