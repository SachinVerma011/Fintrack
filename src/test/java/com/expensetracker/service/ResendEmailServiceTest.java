package com.expensetracker.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ResendEmailServiceTest {

    private static final String EMAIL =
            "test@example.com";

    private static final String LINK =
            "https://fintrack.example/verify?token=test-token";

    private ResendEmailService service(
            ResendEmailService.EmailTransport transport) {

        return new ResendEmailService(
                true,
                "re_fake_test_key",
                "FinTrack <test@example.com>",
                transport
        );
    }

    private String requestBody(HttpRequest request)
            throws Exception {

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        CompletableFuture<String> result =
                new CompletableFuture<>();

        request.bodyPublisher()
                .orElseThrow()
                .subscribe(new Flow.Subscriber<ByteBuffer>() {

                    @Override
                    public void onSubscribe(
                            Flow.Subscription subscription) {

                        subscription.request(Long.MAX_VALUE);
                    }

                    @Override
                    public void onNext(ByteBuffer buffer) {

                        byte[] bytes =
                                new byte[buffer.remaining()];

                        buffer.get(bytes);
                        output.writeBytes(bytes);
                    }

                    @Override
                    public void onError(Throwable error) {
                        result.completeExceptionally(error);
                    }

                    @Override
                    public void onComplete() {

                        result.complete(
                                output.toString(
                                        StandardCharsets.UTF_8));
                    }
                });

        return result.get(5, TimeUnit.SECONDS);
    }

    @Test
    void sendsVerificationEmail() throws Exception {

        AtomicReference<HttpRequest> captured =
                new AtomicReference<>();

        ResendEmailService service = service(request -> {

            captured.set(request);
            return 200;
        });

        service.sendVerificationEmail(EMAIL, LINK);

        assertNotNull(captured.get());

        assertEquals(
                "POST",
                captured.get().method());

        assertEquals(
                "https://api.resend.com/emails",
                captured.get().uri().toString());

        assertEquals(
                "Bearer re_fake_test_key",
                captured.get().headers()
                        .firstValue("Authorization")
                        .orElseThrow());

        String body = requestBody(captured.get());

        assertTrue(body.contains(EMAIL));
        assertTrue(body.contains("Verify your email"));
        assertTrue(body.contains(LINK));
        assertTrue(body.contains("24 hours"));
    }

    @Test
    void sendsPasswordResetEmail() throws Exception {

        AtomicReference<HttpRequest> captured =
                new AtomicReference<>();

        ResendEmailService service = service(request -> {

            captured.set(request);
            return 200;
        });

        service.sendPasswordResetEmail(EMAIL, LINK);

        String body = requestBody(captured.get());

        assertTrue(body.contains("Reset your password"));
        assertTrue(body.contains("15 minutes"));
        assertTrue(body.contains(LINK));
    }

    @Test
    void rejectsDisabledEmailService() {

        ResendEmailService service =
                new ResendEmailService(
                        false,
                        "",
                        "",
                        request -> {
                            fail("Network must not be called.");
                            return 200;
                        });

        assertThrows(
                EmailDeliveryException.class,
                () -> service.sendVerificationEmail(
                        EMAIL, LINK));
    }

    @Test
    void rejectsMissingApiKey() {

        ResendEmailService service =
                new ResendEmailService(
                        true,
                        "",
                        "FinTrack <test@example.com>",
                        request -> {
                            fail("Network must not be called.");
                            return 200;
                        });

        assertThrows(
                EmailDeliveryException.class,
                () -> service.sendVerificationEmail(
                        EMAIL, LINK));
    }

    @Test
    void rejectsInvalidRecipient() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service(request -> 200)
                        .sendVerificationEmail(
                                "invalid-email", LINK));
    }

    @Test
    void rejectsInsecureAccountLink() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service(request -> 200)
                        .sendVerificationEmail(
                                EMAIL,
                                "http://fintrack.example/verify"));
    }

    @Test
    void handlesProviderRejection() {

        assertThrows(
                EmailDeliveryException.class,
                () -> service(request -> 401)
                        .sendVerificationEmail(
                                EMAIL, LINK));
    }

    @Test
    void handlesNetworkFailure() {

        assertThrows(
                EmailDeliveryException.class,
                () -> service(request -> {
                    throw new IOException("Test failure");
                }).sendVerificationEmail(EMAIL, LINK));
    }

    @Test
    void escapesHtmlLinkCharacters() throws Exception {

        AtomicReference<HttpRequest> captured =
                new AtomicReference<>();

        service(request -> {

            captured.set(request);
            return 200;

        }).sendVerificationEmail(
                EMAIL,
                "https://fintrack.example/verify?a=1&b=2");

        assertTrue(requestBody(captured.get())
                .contains("a=1&amp;b=2"));
    }

    @Test
    void handlesProviderRateLimit() {

        assertThrows(
                EmailDeliveryException.class,
                () -> service(request -> 429)
                        .sendPasswordResetEmail(
                                EMAIL, LINK));
    }
}