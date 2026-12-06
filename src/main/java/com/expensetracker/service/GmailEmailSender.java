package com.expensetracker.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GmailEmailSender {

    private static final URI TOKEN_ENDPOINT =
            URI.create("https://oauth2.googleapis.com/token");

    private static final URI SEND_ENDPOINT =
            URI.create(
                "https://gmail.googleapis.com/gmail/v1/users/me/messages/send");

    private static final HttpClient CLIENT =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();

    private static final Pattern ACCESS_TOKEN =
            Pattern.compile(
                "\"access_token\"\\s*:\\s*\"([A-Za-z0-9._~+/=-]+)\"");

    private GmailEmailSender() {
    }

    static void send(
            String clientId,
            String clientSecret,
            String refreshToken,
            String sender,
            String recipient,
            String subject,
            String html) {

        if (blank(clientId)
                || blank(clientSecret)
                || blank(refreshToken)
                || blank(sender)) {

            throw new EmailDeliveryException(
                    "Gmail service is not configured.");
        }

        String raw = encodeMessage(
                sender, recipient, subject, html);

        try {

            String accessToken = requestAccessToken(
                    clientId, clientSecret, refreshToken);

            String payload = "{\"raw\":\"" + raw + "\"}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(SEND_ENDPOINT)
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization",
                            "Bearer " + accessToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            payload, StandardCharsets.UTF_8))
                    .build();

            int status = CLIENT.send(
                    request,
                    HttpResponse.BodyHandlers.discarding()
            ).statusCode();

            if (status < 200 || status >= 300) {
                throw new EmailDeliveryException(
                        "Gmail rejected the email request.");
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new EmailDeliveryException(
                    "Email delivery interrupted.");

        } catch (IOException exception) {

            throw new EmailDeliveryException(
                    "Gmail service is unavailable.");
        }
    }

    private static String requestAccessToken(
            String clientId,
            String clientSecret,
            String refreshToken)
            throws IOException, InterruptedException {

        String form =
                "client_id=" + encode(clientId)
                + "&client_secret=" + encode(clientSecret)
                + "&refresh_token=" + encode(refreshToken)
                + "&grant_type=refresh_token";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(TOKEN_ENDPOINT)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type",
                        "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(
                        form, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = CLIENT.send(
                request,
                HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8));

        if (response.statusCode() != 200) {
            throw new EmailDeliveryException(
                    "Gmail authentication failed.");
        }

        return extractAccessToken(response.body());
    }

    static String extractAccessToken(String json) {

        Matcher matcher = ACCESS_TOKEN.matcher(json);

        if (!matcher.find()) {
            throw new EmailDeliveryException(
                    "Gmail authentication response is invalid.");
        }

        return matcher.group(1);
    }

    static String encodeMessage(
            String sender,
            String recipient,
            String subject,
            String html) {

        validateAddress(sender);
        validateAddress(recipient);

        Objects.requireNonNull(subject);
        Objects.requireNonNull(html);

        if (subject.chars().anyMatch(
                Character::isISOControl)
                || subject.length() > 120) {

            throw new IllegalArgumentException(
                    "Invalid email subject.");
        }

        String encodedSubject =
                "=?UTF-8?B?"
                + Base64.getEncoder().encodeToString(
                    subject.getBytes(StandardCharsets.UTF_8))
                + "?=";

        String encodedHtml = Base64.getMimeEncoder(
                76, new byte[]{13, 10}
        ).encodeToString(
                html.getBytes(StandardCharsets.UTF_8));

        String mime =
                "From: FinTrack <" + sender + ">\r\n"
                + "To: " + recipient + "\r\n"
                + "Subject: " + encodedSubject + "\r\n"
                + "MIME-Version: 1.0\r\n"
                + "Content-Type: text/html; charset=UTF-8\r\n"
                + "Content-Transfer-Encoding: base64\r\n"
                + "\r\n"
                + encodedHtml + "\r\n";

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                    mime.getBytes(StandardCharsets.UTF_8));
    }

    private static void validateAddress(String address) {

        if (address == null
                || address.length() > 254
                || !address.matches(
                    "[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+"
                    + "@[A-Za-z0-9-]+"
                    + "(\\.[A-Za-z0-9-]+)+")) {

            throw new IllegalArgumentException(
                    "Invalid email address.");
        }
    }

    private static String encode(String value) {

        return URLEncoder.encode(
                value, StandardCharsets.UTF_8);
    }

    private static boolean blank(String value) {

        return value == null || value.isBlank();
    }
}