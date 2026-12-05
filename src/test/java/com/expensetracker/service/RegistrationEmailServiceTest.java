package com.expensetracker.service;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationEmailServiceTest {

    private UserService users;
    private EmailVerificationService verification;
    private ResendEmailService email;
    private RegistrationEmailService service;

    private RegistrationDto dto;
    private User user;

    @BeforeEach
    void setup() {

        users = mock(UserService.class);
        verification = mock(EmailVerificationService.class);
        email = mock(ResendEmailService.class);

        service = new RegistrationEmailService(
                users, verification, email);

        ReflectionTestUtils.setField(
                service,
                "publicBaseUrl",
                "https://fintrack.example");

        dto = new RegistrationDto();

        dto.setName("Test User");
        dto.setEmail("test@example.com");
        dto.setPassword("TestPassword123");
        dto.setConfirmPassword("TestPassword123");

        user = new User();

        user.setId(1L);
        user.setEmail(dto.getEmail());

        when(email.isEnabled()).thenReturn(true);
        when(users.registerUser(dto)).thenReturn(user);

        when(verification.requestVerificationToken(user.getEmail()))
                .thenReturn(java.util.Optional.of("test-token"));
    }

    @Test
    void registersUserAndSendsVerificationEmail() {

        service.register(dto);

        verify(users).registerUser(dto);

        verify(verification)
                .requestVerificationToken(user.getEmail());

        verify(email).sendVerificationEmail(
                "test@example.com",
                "https://fintrack.example/verify-email?token=test-token");
    }

    @Test
    void rejectsMissingPublicUrl() {

        ReflectionTestUtils.setField(
                service, "publicBaseUrl", "");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.register(dto));

        verifyNoInteractions(users);
    }

    @Test
    void rejectsInsecurePublicUrl() {

        ReflectionTestUtils.setField(
                service,
                "publicBaseUrl",
                "http://fintrack.example");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.register(dto));

        verifyNoInteractions(users);
    }

    @Test
    void rejectsDisabledEmailService() {

        when(email.isEnabled()).thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.register(dto));

        verifyNoInteractions(users);
    }

    @Test
    void normalizesTrailingSlash() {

        ReflectionTestUtils.setField(
                service,
                "publicBaseUrl",
                "https://fintrack.example/");

        service.register(dto);

        verify(email).sendVerificationEmail(
                user.getEmail(),
                "https://fintrack.example/verify-email?token=test-token");
    }

    @Test
    void handlesDeliveryFailureWithoutExposingToken() {

        doThrow(new EmailDeliveryException(
                "Provider unavailable"))
                .when(email)
                .sendVerificationEmail(
                        anyString(), anyString());

        assertDoesNotThrow(
                () -> service.register(dto));
    }

    @Test
    void handlesDuplicateAccountGenerically() {

        when(users.registerUser(dto))
                .thenThrow(new IllegalArgumentException(
                        "Email is already registered."));

        assertDoesNotThrow(
                () -> service.register(dto));

        verifyNoInteractions(verification);

        verify(email, never())
                .sendVerificationEmail(
                        anyString(), anyString());
    }

    @Test
    void rejectsPublicUrlWithQuery() {

        ReflectionTestUtils.setField(
                service,
                "publicBaseUrl",
                "https://fintrack.example/?redirect=test");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.register(dto));

        verifyNoInteractions(users);
    }
}