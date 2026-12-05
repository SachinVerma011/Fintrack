package com.expensetracker.controller;

import com.expensetracker.service.PasswordRecoveryService;
import com.expensetracker.service.PasswordResetService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResetPasswordControllerTest {

    private PasswordRecoveryService recovery;
    private PasswordResetService reset;
    private ResetPasswordController controller;

    private ExtendedModelMap model;
    private MockHttpServletResponse response;

    private static final String TOKEN = "test-token";
    private static final String PASSWORD = "NewPassword123";

    @BeforeEach
    void setup() {

        recovery = mock(PasswordRecoveryService.class);
        reset = mock(PasswordResetService.class);

        controller = new ResetPasswordController(
                recovery, reset);

        model = new ExtendedModelMap();
        response = new MockHttpServletResponse();
    }

    @Test
    void rendersValidResetPage() {

        when(recovery.isValidResetToken(TOKEN))
                .thenReturn(true);

        assertEquals(
                "reset-password",
                controller.page(TOKEN, model, response));

        assertEquals(true, model.get("validToken"));
        assertEquals(TOKEN, model.get("token"));

        verifyNoInteractions(reset);
    }

    @Test
    void rendersInvalidTokenPage() {

        assertEquals(
                "reset-password",
                controller.page(TOKEN, model, response));

        assertEquals(false, model.get("validToken"));
        assertEquals("", model.get("token"));
    }

    @Test
    void disablesCaching() {

        controller.page(TOKEN, model, response);

        assertEquals(
                "no-store",
                response.getHeader("Cache-Control"));
    }

    @Test
    void preventsReferrerLeakage() {

        controller.page(TOKEN, model, response);

        assertEquals(
                "no-referrer",
                response.getHeader("Referrer-Policy"));
    }

    @Test
    void preventsSearchIndexing() {

        controller.page(TOKEN, model, response);

        assertEquals(
                "noindex, nofollow",
                response.getHeader("X-Robots-Tag"));
    }

    @Test
    void redirectsAfterSuccessfulReset() {

        when(recovery.isValidResetToken(TOKEN))
                .thenReturn(true);

        when(reset.resetPassword(
                TOKEN, PASSWORD, PASSWORD))
                .thenReturn(true);

        assertEquals(
                "redirect:/login?passwordReset",
                controller.submit(
                        TOKEN,
                        PASSWORD,
                        PASSWORD,
                        model,
                        response));
    }

    @Test
    void rejectsInvalidTokenBeforePasswordUpdate() {

        assertEquals(
                "reset-password",
                controller.submit(
                        TOKEN,
                        PASSWORD,
                        PASSWORD,
                        model,
                        response));

        verifyNoInteractions(reset);
    }

    @Test
    void handlesTokenConsumptionFailure() {

        when(recovery.isValidResetToken(TOKEN))
                .thenReturn(true);

        assertEquals(
                "reset-password",
                controller.submit(
                        TOKEN,
                        PASSWORD,
                        PASSWORD,
                        model,
                        response));

        assertEquals(false, model.get("validToken"));
    }

    @Test
    void displaysPasswordValidationError() {

        when(recovery.isValidResetToken(TOKEN))
                .thenReturn(true);

        when(reset.resetPassword(
                TOKEN, PASSWORD, "different"))
                .thenThrow(new IllegalArgumentException(
                        "Passwords do not match."));

        assertEquals(
                "reset-password",
                controller.submit(
                        TOKEN,
                        PASSWORD,
                        "different",
                        model,
                        response));

        assertEquals(
                "Passwords do not match.",
                model.get("error"));
    }

    @Test
    void neverAddsPasswordsToModel() {

        when(recovery.isValidResetToken(TOKEN))
                .thenReturn(true);

        controller.submit(
                TOKEN,
                PASSWORD,
                PASSWORD,
                model,
                response);

        assertFalse(model.containsAttribute("password"));

        assertFalse(
                model.containsAttribute("confirmPassword"));
    }
}