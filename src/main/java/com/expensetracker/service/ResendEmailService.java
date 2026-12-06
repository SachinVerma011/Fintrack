package com.expensetracker.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

@Service
public class ResendEmailService {

    private static final URI ENDPOINT =
            URI.create("https://api.resend.com/emails");

    @Value("${FINTRACK_EMAIL_PROVIDER:resend}")
    private String emailProvider = "resend";

    @Value("${GMAIL_CLIENT_ID:}")
    private String gmailClientId;

    @Value("${GMAIL_CLIENT_SECRET:}")
    private String gmailClientSecret;

    @Value("${GMAIL_REFRESH_TOKEN:}")
    private String gmailRefreshToken;

    @Value("${GMAIL_SENDER_EMAIL:}")
    private String gmailSenderEmail;

    private final boolean enabled;
    private final String apiKey;
    private final String sender;
    private final EmailTransport transport;

    @FunctionalInterface
    interface EmailTransport {

        int send(HttpRequest request)
                throws IOException, InterruptedException;
    }

    @Autowired
    public ResendEmailService(
            @Value("${FINTRACK_EMAIL_ENABLED:false}")
            boolean enabled,

            @Value("${RESEND_API_KEY:}")
            String apiKey,

            @Value("${FINTRACK_EMAIL_FROM:FinTrack <onboarding@resend.dev>}")
            String sender) {

        this(enabled, apiKey, sender, createTransport());
    }

    ResendEmailService(
            boolean enabled,
            String apiKey,
            String sender,
            EmailTransport transport) {

        this.enabled = enabled;
        this.apiKey = apiKey;
        this.sender = sender;
        this.transport = Objects.requireNonNull(transport);
    }

    private static EmailTransport createTransport() {

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        return request -> client.send(
                request,
                HttpResponse.BodyHandlers.discarding()
        ).statusCode();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void sendVerificationEmail(
            String recipient,
            String verificationLink) {

        validateLink(verificationLink);

        String subject = "FinTrack - Verify your email";

        String html = FinTrackEmailTemplates.verification(
                verificationLink);

        sendEmail(recipient, subject, html);
    }

    public void sendPasswordResetEmail(
            String recipient,
            String resetLink) {

        validateLink(resetLink);

        String subject = "FinTrack - Reset your password";

        String html = FinTrackEmailTemplates.passwordReset(
                resetLink);

        sendEmail(recipient, subject, html);
    }

    public void sendEmail(
            String recipient,
            String subject,
            String html) {

        if (!enabled) {
            throw new EmailDeliveryException(
                    "Email delivery is disabled.");
        }

        if ("gmail".equalsIgnoreCase(emailProvider)) {

            GmailEmailSender.send(
                    gmailClientId,
                    gmailClientSecret,
                    gmailRefreshToken,
                    gmailSenderEmail,
                    recipient,
                    subject,
                    html);

            return;
        }

        if (!"resend".equalsIgnoreCase(emailProvider)) {
            throw new EmailDeliveryException(
                    "Unsupported email provider.");
        }

        if (apiKey == null ||
                !apiKey.startsWith("re_") ||
                apiKey.chars().anyMatch(Character::isWhitespace)) {

            throw new EmailDeliveryException(
                    "Email service is not configured.");
        }

        if (sender == null || sender.isBlank()) {
            throw new EmailDeliveryException(
                    "Email sender is not configured.");
        }

        if (recipient == null ||
                recipient.length() > 254 ||
                !recipient.matches(
                        "[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")) {

            throw new IllegalArgumentException(
                    "Invalid email recipient.");
        }

        Objects.requireNonNull(subject);
        Objects.requireNonNull(html);

        String body = "{"
                + "\"from\":" + json(sender) + ","
                + "\"to\":[" + json(recipient) + "],"
                + "\"subject\":" + json(subject) + ","
                + "\"html\":" + json(html)
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(ENDPOINT)
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        body, StandardCharsets.UTF_8))
                .build();

        try {

            int status = transport.send(request);

            if (status < 200 || status >= 300) {

                throw new EmailDeliveryException(
                        "Email provider rejected the request.");
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new EmailDeliveryException(
                    "Email delivery interrupted.");

        } catch (IOException exception) {

            throw new EmailDeliveryException(
                    "Email provider is unavailable.");
        }
    }

    private static void validateLink(String link) {

        if (link == null) {
            throw new IllegalArgumentException(
                    "Invalid account link.");
        }

        URI uri = URI.create(link);

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getFragment() != null) {

            throw new IllegalArgumentException(
                    "A valid HTTPS account link is required.");
        }
    }

    private static String escapeHtml(String value) {

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String json(String value) {

        StringBuilder result = new StringBuilder("\"");

        for (int i = 0; i < value.length(); i++) {

            char c = value.charAt(i);

            switch (c) {

                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                case '\b' -> result.append("\\b");
                case '\f' -> result.append("\\f");

                default -> {

                    if (c < 32) {
                        result.append(
                                String.format("\\u%04x", (int) c));
                    } else {
                        result.append(c);
                    }
                }
            }
        }

        return result.append('"').toString();
    }
}