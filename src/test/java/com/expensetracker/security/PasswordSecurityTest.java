
package com.expensetracker.security;

import com.expensetracker.config.SecurityConfig;
import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack BCrypt Password Security Tests")
class PasswordSecurityTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;

    private UserService userService;

    private static final String RAW_PASSWORD =
            "FinTrack@Secure123";

    private static final String USER_EMAIL =
            "password-security@fintrack.example";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        SecurityConfig securityConfig =
                new SecurityConfig();

        passwordEncoder =
                securityConfig.passwordEncoder();

        userService = new UserService(
                userRepository,
                passwordEncoder
        );
    }

    // ==========================================
    // TC-01: PRODUCTION ENCODER CONFIGURATION
    // ==========================================

    @Test
    @DisplayName("TC-01: Verify production BCrypt encoder configuration")
    void shouldUseProductionBCryptPasswordEncoder() {

        assertNotNull(passwordEncoder);

        assertInstanceOf(
                BCryptPasswordEncoder.class,
                passwordEncoder
        );

        String encodedPassword =
                passwordEncoder.encode(RAW_PASSWORD);

        assertNotNull(encodedPassword);

        assertEquals(
                60,
                encodedPassword.length()
        );

        assertTrue(
                encodedPassword.matches(
                        "^\\$2[aby]\\$10\\$[./A-Za-z0-9]{53}$"
                ),
                "Expected BCrypt hash with cost factor 10"
        );

        assertTrue(
                passwordEncoder.matches(
                        RAW_PASSWORD,
                        encodedPassword
                )
        );

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-02: PASSWORD HASHING
    // ==========================================

    @Test
    @DisplayName("TC-02: Protect plaintext passwords through hashing")
    void shouldHashPasswordInsteadOfStoringPlaintext() {

        String encodedPassword =
                passwordEncoder.encode(RAW_PASSWORD);

        assertAll(

                "Verify password hashing",

                () -> assertNotNull(
                        encodedPassword
                ),

                () -> assertFalse(
                        encodedPassword.isBlank()
                ),

                () -> assertNotEquals(
                        RAW_PASSWORD,
                        encodedPassword
                ),

                () -> assertFalse(
                        encodedPassword.contains(
                                RAW_PASSWORD
                        )
                ),

                () -> assertEquals(
                        60,
                        encodedPassword.length()
                ),

                () -> assertTrue(
                        passwordEncoder.matches(
                                RAW_PASSWORD,
                                encodedPassword
                        )
                )
        );

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-03: CORRECT PASSWORD MATCHING
    // ==========================================

    @Test
    @DisplayName("TC-03: Match correct passwords")
    void shouldMatchCorrectPasswords() {

        List<String> passwords = List.of(

                "FinTrack@123",

                "StrongPassword2026!",

                "Finance#Security$456"
        );

        for (String rawPassword : passwords) {

            String encodedPassword =
                    passwordEncoder.encode(rawPassword);

            assertTrue(
                    passwordEncoder.matches(
                            rawPassword,
                            encodedPassword
                    )
            );

            assertNotEquals(
                    rawPassword,
                    encodedPassword
            );
        }

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-04: INCORRECT PASSWORD REJECTION
    // ==========================================

    @Test
    @DisplayName("TC-04: Reject incorrect passwords")
    void shouldRejectIncorrectPasswords() {

        String encodedPassword =
                passwordEncoder.encode(RAW_PASSWORD);

        List<String> incorrectPasswords = List.of(

                "WrongPassword123",

                "FinTrack@Secure124",

                "FinTrack@Secure",

                "12345678",

                "",

                "        "
        );

        for (String incorrectPassword :
                incorrectPasswords) {

            assertFalse(
                    passwordEncoder.matches(
                            incorrectPassword,
                            encodedPassword
                    ),
                    "Incorrect password must not match"
            );
        }

        assertTrue(
                passwordEncoder.matches(
                        RAW_PASSWORD,
                        encodedPassword
                )
        );

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-05: RANDOM SALT
    // ==========================================

    @Test
    @DisplayName("TC-05: Generate unique salted hashes for identical passwords")
    void shouldGenerateUniqueSaltedPasswordHashes() {

        String firstHash =
                passwordEncoder.encode(RAW_PASSWORD);

        String secondHash =
                passwordEncoder.encode(RAW_PASSWORD);

        String thirdHash =
                passwordEncoder.encode(RAW_PASSWORD);

        assertNotEquals(
                firstHash,
                secondHash
        );

        assertNotEquals(
                firstHash,
                thirdHash
        );

        assertNotEquals(
                secondHash,
                thirdHash
        );

        // BCrypt salt occupies characters 7 through 28.

        String firstSalt =
                firstHash.substring(7, 29);

        String secondSalt =
                secondHash.substring(7, 29);

        String thirdSalt =
                thirdHash.substring(7, 29);

        assertNotEquals(
                firstSalt,
                secondSalt
        );

        assertNotEquals(
                firstSalt,
                thirdSalt
        );

        assertNotEquals(
                secondSalt,
                thirdSalt
        );

        // Every independently generated hash must match.

        for (String hash : List.of(
                firstHash,
                secondHash,
                thirdHash
        )) {

            assertTrue(
                    passwordEncoder.matches(
                            RAW_PASSWORD,
                            hash
                    )
            );
        }

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-06: CASE AND WHITESPACE SENSITIVITY
    // ==========================================

    @Test
    @DisplayName("TC-06: Preserve password case and whitespace")
    void shouldPreservePasswordCaseAndWhitespace() {

        String rawPassword =
                "FinTrack@Case123";

        String encodedPassword =
                passwordEncoder.encode(rawPassword);

        assertTrue(
                passwordEncoder.matches(
                        rawPassword,
                        encodedPassword
                )
        );

        assertFalse(
                passwordEncoder.matches(
                        "fintrack@case123",
                        encodedPassword
                )
        );

        assertFalse(
                passwordEncoder.matches(
                        "FINTRACK@CASE123",
                        encodedPassword
                )
        );

        assertFalse(
                passwordEncoder.matches(
                        " " + rawPassword,
                        encodedPassword
                )
        );

        assertFalse(
                passwordEncoder.matches(
                        rawPassword + " ",
                        encodedPassword
                )
        );

        String passwordWithSpaces =
                "  FinTrack@Case123  ";

        String spacedHash =
                passwordEncoder.encode(
                        passwordWithSpaces
                );

        assertTrue(
                passwordEncoder.matches(
                        passwordWithSpaces,
                        spacedHash
                )
        );

        assertFalse(
                passwordEncoder.matches(
                        passwordWithSpaces.trim(),
                        spacedHash
                )
        );

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-07: UNICODE PASSWORD SUPPORT
    // ==========================================

    @Test
    @DisplayName("TC-07: Support Unicode and multilingual passwords")
    void shouldSupportUnicodePasswords() {

        String hindiPassword =
                "\u0928\u092E\u0938\u094D\u0924\u0947@123";

        String accentedPassword =
                "Financ\u00E9@S\u00E9curit\u00E9123";

        String emojiPassword =
                "FinTrack\uD83D\uDD12@2026";

        List<String> passwords = List.of(

                hindiPassword,

                accentedPassword,

                emojiPassword
        );

        for (String rawPassword : passwords) {

            assertTrue(
                    rawPassword.getBytes(
                            StandardCharsets.UTF_8
                    ).length <= 72
            );

            String encodedPassword =
                    passwordEncoder.encode(rawPassword);

            assertNotEquals(
                    rawPassword,
                    encodedPassword
            );

            assertTrue(
                    passwordEncoder.matches(
                            rawPassword,
                            encodedPassword
                    )
            );

            assertFalse(
                    passwordEncoder.matches(
                            rawPassword + "X",
                            encodedPassword
                    )
            );
        }

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-08: INVALID ENCODED PASSWORDS
    // ==========================================

    @Test
    @DisplayName("TC-08: Reject invalid and malformed password hashes")
    void shouldRejectInvalidEncodedPasswords() {

        List<String> invalidHashes = List.of(

                "",

                "plaintext-password",

                "invalid-bcrypt-hash",

                "$2a$10$short",

                "5f4dcc3b5aa765d61d8327deb882cf99"
        );

        for (String invalidHash : invalidHashes) {

            assertFalse(
                    passwordEncoder.matches(
                            RAW_PASSWORD,
                            invalidHash
                    )
            );
        }

        assertFalse(
                passwordEncoder.matches(
                        RAW_PASSWORD,
                        null
                )
        );

        // Null encoding behavior depends on the Spring Security version.

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TC-09: REAL REGISTRATION PASSWORD HASHING
    // ==========================================

    @Test
    @DisplayName("TC-09: Register user with actual BCrypt password hashing")
    void shouldStoreEncodedPasswordDuringRegistration() {

        RegistrationDto registration =
                createRegistration(
                        "  FinTrack Security User  ",
                        "  PASSWORD-SECURITY@FINTRACK.EXAMPLE  ",
                        RAW_PASSWORD
                );

        mockSuccessfulRegistration();

        User registeredUser =
                userService.registerUser(registration);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository)
                .existsByEmail(USER_EMAIL);

        verify(userRepository)
                .save(userCaptor.capture());

        User savedUser =
                userCaptor.getValue();

        assertNotNull(registeredUser);

        assertSame(
                savedUser,
                registeredUser
        );

        assertAll(

                "Verify registered user security",

                () -> assertEquals(
                        "FinTrack Security User",
                        savedUser.getName()
                ),

                () -> assertEquals(
                        USER_EMAIL,
                        savedUser.getEmail()
                ),

                () -> assertEquals(
                        "ROLE_USER",
                        savedUser.getRole()
                ),

                () -> assertNotNull(
                        savedUser.getPassword()
                ),

                () -> assertNotEquals(
                        RAW_PASSWORD,
                        savedUser.getPassword()
                ),

                () -> assertTrue(
                        passwordEncoder.matches(
                                RAW_PASSWORD,
                                savedUser.getPassword()
                        )
                ),

                () -> assertFalse(
                        passwordEncoder.matches(
                                "WrongPassword123",
                                savedUser.getPassword()
                        )
                ),

                () -> assertTrue(
                        savedUser.getPassword().matches(
                                "^\\$2[aby]\\$10\\$[./A-Za-z0-9]{53}$"
                        )
                )
        );

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-10: BCRYPT 72-BYTE PASSWORD LIMIT
    // ==========================================

    @Test
    @DisplayName("TC-10: Enforce BCrypt 72-byte password boundary")
    void shouldEnforceBCryptPasswordByteLimit() {

        String validAsciiPassword =
                "A".repeat(72);

        String invalidAsciiPassword =
                "A".repeat(73);

        // Each accented character uses two UTF-8 bytes.

        String validUnicodePassword =
                "\u00E9".repeat(36);

        String invalidUnicodePassword =
                "\u00E9".repeat(37);

        assertEquals(
                72,
                utf8Length(validAsciiPassword)
        );

        assertEquals(
                73,
                utf8Length(invalidAsciiPassword)
        );

        assertEquals(
                72,
                utf8Length(validUnicodePassword)
        );

        assertEquals(
                74,
                utf8Length(invalidUnicodePassword)
        );

        when(
                userRepository.existsByEmail(USER_EMAIL)
        ).thenReturn(false);

        // Reject passwords exceeding the byte limit.

        for (String invalidPassword : List.of(

                invalidAsciiPassword,

                invalidUnicodePassword

        )) {

            RegistrationDto invalidRegistration =
                    createRegistration(
                            "Security Test User",
                            USER_EMAIL,
                            invalidPassword
                    );

            IllegalArgumentException exception =
                    assertThrows(

                            IllegalArgumentException.class,

                            () -> userService.registerUser(
                                    invalidRegistration
                            )
                    );

            assertEquals(
                    "Password is too long.",
                    exception.getMessage()
            );
        }

        // Invalid passwords must not reach persistence.

        verify(userRepository, never())
                .save(any(User.class));

        // Allow passwords at exactly 72 UTF-8 bytes.

        when(
                userRepository.save(any(User.class))
        ).thenAnswer(
                invocation -> invocation.getArgument(0)
        );

        for (String validPassword : List.of(

                validAsciiPassword,

                validUnicodePassword

        )) {

            RegistrationDto validRegistration =
                    createRegistration(
                            "Security Test User",
                            USER_EMAIL,
                            validPassword
                    );

            User registeredUser =
                    userService.registerUser(
                            validRegistration
                    );

            assertNotNull(registeredUser);

            assertNotEquals(
                    validPassword,
                    registeredUser.getPassword()
            );

            assertTrue(
                    passwordEncoder.matches(
                            validPassword,
                            registeredUser.getPassword()
                    )
            );

            assertEquals(
                    "ROLE_USER",
                    registeredUser.getRole()
            );
        }

        verify(userRepository, times(4))
                .existsByEmail(USER_EMAIL);

        verify(userRepository, times(2))
                .save(any(User.class));

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // HELPER: MOCK SUCCESSFUL REGISTRATION
    // ==========================================

    private void mockSuccessfulRegistration() {

        when(
                userRepository.existsByEmail(USER_EMAIL)
        ).thenReturn(false);

        when(
                userRepository.save(any(User.class))
        ).thenAnswer(
                invocation -> invocation.getArgument(0)
        );
    }

    // ==========================================
    // HELPER: CREATE REGISTRATION DTO
    // ==========================================

    private RegistrationDto createRegistration(

            String name,

            String email,

            String password

    ) {

        RegistrationDto registration =
                new RegistrationDto();

        registration.setName(name);

        registration.setEmail(email);

        registration.setPassword(password);

        registration.setConfirmPassword(password);

        return registration;
    }

    // ==========================================
    // HELPER: UTF-8 BYTE LENGTH
    // ==========================================

    private int utf8Length(String value) {

        return value.getBytes(
                StandardCharsets.UTF_8
        ).length;
    }
}
