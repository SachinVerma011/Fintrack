package com.expensetracker.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FinTrackEmailTemplatesTest {

    private static final String VERIFY_LINK =
            "https://fintrack.example/verify-email?token=test-token";

    private static final String RESET_LINK =
            "https://fintrack.example/reset-password?token=test-token";

    @Test
    void verificationContainsBrand() {

        String html =
                FinTrackEmailTemplates.verification(VERIFY_LINK);

        assertTrue(html.contains("FinTrack"));

        assertTrue(html.contains(
                "Financial Clarity. Smarter Decisions."));
    }

    @Test
    void verificationContainsActionButton() {

        String html =
                FinTrackEmailTemplates.verification(VERIFY_LINK);

        assertTrue(html.contains("Verify Email Address"));

        assertTrue(html.contains(
                "href=\"" + VERIFY_LINK + "\""));
    }

    @Test
    void verificationContainsExpiry() {

        assertTrue(
                FinTrackEmailTemplates.verification(VERIFY_LINK)
                        .contains("24 hours"));
    }

    @Test
    void verificationContainsSecurityNotice() {

        assertTrue(
                FinTrackEmailTemplates.verification(VERIFY_LINK)
                        .contains("If you did not register"));
    }

    @Test
    void resetContainsActionButton() {

        String html =
                FinTrackEmailTemplates.passwordReset(RESET_LINK);

        assertTrue(html.contains("Reset Password"));

        assertTrue(html.contains(
                "href=\"" + RESET_LINK + "\""));
    }

    @Test
    void resetContainsExpiry() {

        assertTrue(
                FinTrackEmailTemplates.passwordReset(RESET_LINK)
                        .contains("15 minutes"));
    }

    @Test
    void resetContainsSecurityNotice() {

        assertTrue(
                FinTrackEmailTemplates.passwordReset(RESET_LINK)
                        .contains("If you did not request this"));
    }

    @Test
    void escapesQueryStringAmpersands() {

        String html =
                FinTrackEmailTemplates.verification(
                    VERIFY_LINK + "&source=email");

        assertTrue(html.contains("&amp;source=email"));

        assertFalse(html.contains("&source=email"));
    }

    @Test
    void rejectsInsecureHttpLink() {

        assertThrows(
                IllegalArgumentException.class,
                () -> FinTrackEmailTemplates.verification(
                    "http://fintrack.example/verify-email"));
    }

    @Test
    void rejectsJavascriptLink() {

        assertThrows(
                IllegalArgumentException.class,
                () -> FinTrackEmailTemplates.passwordReset(
                    "javascript:alert(1)"));
    }

    @Test
    void rejectsLinkContainingUserInfo() {

        assertThrows(
                IllegalArgumentException.class,
                () -> FinTrackEmailTemplates.verification(
                    "https://user@fintrack.example/verify-email"));
    }

    @Test
    void rejectsLinkContainingFragment() {

        assertThrows(
                IllegalArgumentException.class,
                () -> FinTrackEmailTemplates.passwordReset(
                    RESET_LINK + "#fragment"));
    }

    @Test
    void includesResponsiveEmailLayout() {

        String html =
                FinTrackEmailTemplates.verification(VERIFY_LINK);

        assertTrue(html.contains("viewport"));

        assertTrue(html.contains("max-width:600px"));

        assertTrue(html.contains("role=\"presentation\""));
    }

    @Test
    void containsNoExternalTrackingImagesOrScripts() {

        String html =
                FinTrackEmailTemplates.passwordReset(RESET_LINK);

        assertFalse(html.contains("<script"));

        assertFalse(html.contains("<img"));

        assertFalse(html.contains("<iframe"));
    }
}