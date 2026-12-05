package com.expensetracker.controller;

import com.expensetracker.service.PasswordRecoveryService;
import com.expensetracker.service.PasswordResetService;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class ResetPasswordController {

    private final PasswordRecoveryService recovery;
    private final PasswordResetService reset;

    public ResetPasswordController(
            PasswordRecoveryService recovery,
            PasswordResetService reset) {

        this.recovery = recovery;
        this.reset = reset;
    }

    @GetMapping("/reset-password")
    public String page(
            @RequestParam(defaultValue = "") String token,
            Model model,
            HttpServletResponse response) {

        protectResponse(response);

        return render(token, model);
    }

    @PostMapping("/reset-password")
    public String submit(
            @RequestParam(defaultValue = "") String token,
            @RequestParam(defaultValue = "") String password,
            @RequestParam(defaultValue = "") String confirmPassword,
            Model model,
            HttpServletResponse response) {

        protectResponse(response);

        if (!recovery.isValidResetToken(token)) {

            return invalid(model);
        }

        try {

            if (reset.resetPassword(
                    token, password, confirmPassword)) {

                return "redirect:/login?passwordReset";
            }

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "error", exception.getMessage());

            return render(token, model);
        }

        return invalid(model);
    }

    private String invalid(Model model) {

        model.addAttribute("validToken", false);
        model.addAttribute("token", "");

        return "reset-password";
    }

    private String render(String token, Model model) {

        boolean valid =
                recovery.isValidResetToken(token);

        model.addAttribute("validToken", valid);
        model.addAttribute("token", valid ? token : "");

        return "reset-password";
    }

    private void protectResponse(
            HttpServletResponse response) {

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("X-Robots-Tag", "noindex, nofollow");
    }
}