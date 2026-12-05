
package com.expensetracker.controller;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.service.UserService;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    private final UserService userService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.expensetracker.service.AsyncAuthenticationService asyncAuthentication;

    @org.springframework.beans.factory.annotation.Value(
        "${fintrack.email.verification-required:false}"
    )
    private boolean verificationRequired;

    public AuthController(UserService userService) {

        this.userService = userService;
    }

    // Login page
    @GetMapping("/login")
    public String loginPage() {

        return "login";
    }

    // Registration page
    @GetMapping("/register")
    public String registrationPage(Model model) {

        model.addAttribute(
                "user", new RegistrationDto());

        return "register";
    }

    // Register new user
    @PostMapping("/register")
    public String registerUser(

            @Valid @ModelAttribute("user")
            RegistrationDto registrationDto,

            BindingResult result,
            Model model) {

        if (result.hasErrors()) {
            return "register";
        }

        try {

            if (verificationRequired) {

                if (!asyncAuthentication.register(registrationDto)) {

                    model.addAttribute(
                            "error",
                            "Registration is temporarily busy. Please try again.");

                    return "register";
                }

                return "redirect:/login?verificationPending";
            }

            userService.registerUser(registrationDto);

        } catch (IllegalArgumentException ex) {

            model.addAttribute(
                    "error", ex.getMessage());

            return "register";

        } catch (DataIntegrityViolationException ex) {

            model.addAttribute(
                    "error", "Unable to register. Email may already exist.");

            return "register";
        }

        return "redirect:/login?registered";
    }
}
