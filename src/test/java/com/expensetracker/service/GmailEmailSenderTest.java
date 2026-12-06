package com.expensetracker.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class GmailEmailSenderTest {

    @Test
    void shouldCreateValidMimeMessage() {

        String raw = GmailEmailSender.encodeMessage(
                "sender@example.com",
                "recipient@example.com",
                "FinTrack Test",
                "<h1>Hello</h1>");

        String mime = new String(
                Base64.getUrlDecoder().decode(raw),
                StandardCharsets.UTF_8);

        assertTrue(mime.contains(
                "From: FinTrack <sender@example.com>"));

        assertTrue(mime.contains(
                "To: recipient@example.com"));

        assertTrue(mime.contains(
                "Content-Type: text/html; charset=UTF-8"));

        assertTrue(mime.contains(
                "Content-Transfer-Encoding: base64"));

        String body = mime.split("\r\n\r\n", 2)[1];

        assertEquals("<h1>Hello</h1>",
                new String(
                    Base64.getMimeDecoder().decode(body),
                    StandardCharsets.UTF_8));
    }

    @Test
    void shouldRejectRecipientHeaderInjection() {

        assertThrows(IllegalArgumentException.class,
                () -> GmailEmailSender.encodeMessage(
                    "sender@example.com",
                    "user@example.com\r\nBcc: other@example.com",
                    "Test",
                    "Hello"));
    }

    @Test
    void shouldRejectSenderHeaderInjection() {

        assertThrows(IllegalArgumentException.class,
                () -> GmailEmailSender.encodeMessage(
                    "sender@example.com\r\nBcc: other@example.com",
                    "user@example.com",
                    "Test",
                    "Hello"));
    }

    @Test
    void shouldRejectSubjectHeaderInjection() {

        assertThrows(IllegalArgumentException.class,
                () -> GmailEmailSender.encodeMessage(
                    "sender@example.com",
                    "user@example.com",
                    "Test\r\nBcc: other@example.com",
                    "Hello"));
    }

    @Test
    void shouldExtractAccessToken() {

        assertEquals("test-token_123",
                GmailEmailSender.extractAccessToken(
                    "{\"access_token\":\"test-token_123\","
                    + "\"expires_in\":3600}"));
    }

    @Test
    void shouldRejectInvalidTokenResponse() {

        assertThrows(EmailDeliveryException.class,
                () -> GmailEmailSender.extractAccessToken(
                    "{\"error\":\"invalid_grant\"}"));
    }

    @Test
    void shouldRejectMissingCredentials() {

        assertThrows(EmailDeliveryException.class,
                () -> GmailEmailSender.send(
                    "", "", "",
                    "sender@example.com",
                    "user@example.com",
                    "Test",
                    "Hello"));
    }
}