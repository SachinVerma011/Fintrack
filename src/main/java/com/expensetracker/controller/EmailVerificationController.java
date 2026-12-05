package com.expensetracker.controller;

import com.expensetracker.service.EmailVerificationService;
import com.expensetracker.service.SecureActivationService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;

@Controller
public class EmailVerificationController {

    private final EmailVerificationService verification;
    private final SecureActivationService activation;

    public EmailVerificationController(
            EmailVerificationService verification,
            SecureActivationService activation) {

        this.verification = verification;
        this.activation = activation;
    }

    @GetMapping("/verify-email")
    public String verificationPage(
            @RequestParam(defaultValue = "") String token,
            Model model,
            HttpServletResponse response) {

        protectResponse(response);

        return render(token, model);
    }

    @PostMapping("/verify-email")
    public String confirmVerification(
            @RequestParam(defaultValue = "") String token,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(defaultValue = "") String password,
            @RequestParam(defaultValue = "") String confirmPassword,
            Model model,
            HttpServletResponse response) {

        protectResponse(response);

        try {

            if (activation.activate(
                    token,
                    name,
                    password,
                    confirmPassword)) {

                return "redirect:/login?verified";
            }

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "error", exception.getMessage());

            return render(token, model);
        }

        return "redirect:/login?invalidToken";
    }

    private String render(String token, Model model) {

        boolean valid =
                verification.isValidToken(token);

        model.addAttribute("validToken", valid);
        model.addAttribute("token", valid ? token : "");

        return "verify-email";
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