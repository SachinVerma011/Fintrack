package com.expensetracker.service;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack User Service Unit Tests")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private static final String NAME =
            "FinTrack Test User";

    private static final String EMAIL =
            "test@fintrack.example";

    private static final String RAW_PASSWORD =
            "TestPassword@123";

    private static final String ENCODED_PASSWORD =
            "mock-encoded-password";

    private User existingUser;

    @BeforeEach
    void setUp() {

        existingUser = new User();

        existingUser.setId(1L);
        existingUser.setName(NAME);
        existingUser.setEmail(EMAIL);
        existingUser.setPassword(ENCODED_PASSWORD);
        existingUser.setRole("ROLE_USER");
    }

    // TEST 01 - Successful registration

    @Test
    @DisplayName("TC-01: Register new user successfully")
    void shouldRegisterNewUser() {

        RegistrationDto dto = createValidRegistrationDto();

        mockSuccessfulRegistration(EMAIL, RAW_PASSWORD);

        User result = userService.registerUser(dto);

        User savedUser = captureSavedUser();

        assertNotNull(result);
        assertSame(savedUser, result);

        assertAll(
                () -> assertEquals(100L, result.getId()),
                () -> assertEquals(NAME, result.getName()),
                () -> assertEquals(EMAIL, result.getEmail()),
                () -> assertEquals(
                        ENCODED_PASSWORD,
                        result.getPassword()
                ),
                () -> assertEquals(
                        "ROLE_USER",
                        result.getRole()
                )
        );

        verify(userRepository).existsByEmail(EMAIL);

        verify(passwordEncoder).encode(RAW_PASSWORD);
    }

    // TEST 02 - Password encoding

    @Test
    @DisplayName("TC-02: Encode password before saving")
    void shouldEncodePasswordBeforeSaving() {

        mockSuccessfulRegistration(EMAIL, RAW_PASSWORD);

        userService.registerUser(
                createValidRegistrationDto()
        );

        User savedUser = captureSavedUser();

        assertEquals(
                ENCODED_PASSWORD,
                savedUser.getPassword()
        );

        verify(passwordEncoder).encode(RAW_PASSWORD);
    }

    // TEST 03 - Prevent plaintext password storage

    @Test
    @DisplayName("TC-03: Never store plaintext password")
    void shouldNeverStorePlaintextPassword() {

        mockSuccessfulRegistration(EMAIL, RAW_PASSWORD);

        userService.registerUser(
                createValidRegistrationDto()
        );

        User savedUser = captureSavedUser();

        assertNotNull(savedUser.getPassword());

        assertNotEquals(
                RAW_PASSWORD,
                savedUser.getPassword()
        );

        assertEquals(
                ENCODED_PASSWORD,
                savedUser.getPassword()
        );
    }

    // TEST 04 - Default user role

    @Test
    @DisplayName("TC-04: Assign default ROLE_USER")
    void shouldAssignDefaultUserRole() {

        mockSuccessfulRegistration(EMAIL, RAW_PASSWORD);

        userService.registerUser(
                createValidRegistrationDto()
        );

        User savedUser = captureSavedUser();

        assertEquals("ROLE_USER", savedUser.getRole());

        assertNotEquals("ROLE_ADMIN", savedUser.getRole());
    }

    // TEST 05 - Uppercase email normalization

    @Test
    @DisplayName("TC-05: Convert email to lowercase")
    void shouldNormalizeUppercaseEmail() {

        RegistrationDto dto = createRegistrationDto(
                NAME,
                "TEST@FINTRACK.EXAMPLE",
                RAW_PASSWORD,
                RAW_PASSWORD
        );

        mockSuccessfulRegistration(EMAIL, RAW_PASSWORD);

        userService.registerUser(dto);

        assertEquals(
                EMAIL,
                captureSavedUser().getEmail()
        );

        verify(userRepository).existsByEmail(EMAIL);
    }

    // TEST 06 - Email and name whitespace

    @Test
    @DisplayName("TC-06: Remove email and name whitespace")
    void shouldTrimEmailAndNameWhitespace() {

        RegistrationDto dto = createRegistrationDto(
                "  FinTrack Test User  ",
                "  test@fintrack.example  ",
                RAW_PASSWORD,
                RAW_PASSWORD
        );

        mockSuccessfulRegistration(EMAIL, RAW_PASSWORD);

        userService.registerUser(dto);

        User savedUser = captureSavedUser();

        assertEquals(EMAIL, savedUser.getEmail());

        assertEquals(NAME, savedUser.getName());

        verify(userRepository).existsByEmail(EMAIL);
    }

    // TEST 07 - Duplicate email

    @Test
    @DisplayName("TC-07: Prevent duplicate registration")
    void shouldPreventDuplicateEmailRegistration() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> userService.registerUser(
                                createValidRegistrationDto()
                        )
                );

        assertEquals(
                "Email is already registered.",
                exception.getMessage()
        );

        verify(userRepository).existsByEmail(EMAIL);

        verify(userRepository, never())
                .save(any(User.class));

        verify(passwordEncoder, never())
                .encode(anyString());
    }

    // TEST 08 - Case insensitive duplicate email

    @Test
    @DisplayName("TC-08: Prevent case insensitive duplicate")
    void shouldPreventCaseInsensitiveDuplicateEmail() {

        RegistrationDto dto = createRegistrationDto(
                NAME,
                "  TEST@FINTRACK.EXAMPLE  ",
                RAW_PASSWORD,
                RAW_PASSWORD
        );

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> userService.registerUser(dto)
                );

        assertEquals(
                "Email is already registered.",
                exception.getMessage()
        );

        verify(userRepository).existsByEmail(EMAIL);

        verify(userRepository, never())
                .save(any(User.class));

        verify(passwordEncoder, never())
                .encode(anyString());
    }

    // TEST 09 - Password mismatch

    @Test
    @DisplayName("TC-09: Reject mismatched passwords")
    void shouldRejectMismatchedPasswords() {

        RegistrationDto dto = createRegistrationDto(
                NAME,
                EMAIL,
                RAW_PASSWORD,
                "DifferentPassword@123"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> userService.registerUser(dto)
                );

        assertEquals(
                "Passwords do not match.",
                exception.getMessage()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verify(passwordEncoder, never())
                .encode(anyString());
    }

    // TEST 10 - Password exceeds 72 bytes

    @Test
    @DisplayName("TC-10: Reject password exceeding 72 bytes")
    void shouldRejectPasswordExceeding72Bytes() {

        String password = "A".repeat(73);

        assertEquals(
                73,
                password.getBytes(StandardCharsets.UTF_8).length
        );

        RegistrationDto dto = createRegistrationDto(
                NAME,
                EMAIL,
                password,
                password
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> userService.registerUser(dto)
                );

        assertEquals(
                "Password is too long.",
                exception.getMessage()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verify(passwordEncoder, never())
                .encode(anyString());
    }

    // TEST 11 - Exactly 72 bytes

    @Test
    @DisplayName("TC-11: Accept exactly 72 bytes")
    void shouldAcceptPasswordAt72ByteBoundary() {

        String password = "A".repeat(72);

        assertEquals(
                72,
                password.getBytes(StandardCharsets.UTF_8).length
        );

        RegistrationDto dto = createRegistrationDto(
                NAME,
                EMAIL,
                password,
                password
        );

        mockSuccessfulRegistration(EMAIL, password);

        User result = assertDoesNotThrow(
                () -> userService.registerUser(dto)
        );

        assertNotNull(result);

        assertEquals(
                ENCODED_PASSWORD,
                captureSavedUser().getPassword()
        );

        verify(passwordEncoder).encode(password);
    }

    // TEST 12 - Oversized Unicode password

    @Test
    @DisplayName("TC-12: Reject oversized Unicode password")
    void shouldRejectOversizedUnicodePassword() {

        String password = "\u00E9".repeat(37);

        assertEquals(37, password.length());

        assertEquals(
                74,
                password.getBytes(StandardCharsets.UTF_8).length
        );

        RegistrationDto dto = createRegistrationDto(
                NAME,
                EMAIL,
                password,
                password
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> userService.registerUser(dto)
                );

        assertEquals(
                "Password is too long.",
                exception.getMessage()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verify(passwordEncoder, never())
                .encode(anyString());
    }

    // TEST 13 - Unicode byte boundary

    @Test
    @DisplayName("TC-13: Accept Unicode password at 72 bytes")
    void shouldAcceptUnicodePasswordAtByteBoundary() {

        String password = "\u00E9".repeat(36);

        assertEquals(36, password.length());

        assertEquals(
                72,
                password.getBytes(StandardCharsets.UTF_8).length
        );

        RegistrationDto dto = createRegistrationDto(
                NAME,
                EMAIL,
                password,
                password
        );

        mockSuccessfulRegistration(EMAIL, password);

        User result = assertDoesNotThrow(
                () -> userService.registerUser(dto)
        );

        assertNotNull(result);

        assertEquals(
                ENCODED_PASSWORD,
                captureSavedUser().getPassword()
        );

        verify(passwordEncoder).encode(password);
    }

    // TEST 14 - Find user by email

    @Test
    @DisplayName("TC-14: Find registered user by email")
    void shouldFindUserByEmail() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(existingUser));

        User result = userService.findByEmail(EMAIL);

        assertNotNull(result);

        assertSame(existingUser, result);

        assertAll(
                () -> assertEquals(1L, result.getId()),
                () -> assertEquals(EMAIL, result.getEmail()),
                () -> assertEquals(NAME, result.getName()),
                () -> assertEquals(
                        "ROLE_USER",
                        result.getRole()
                )
        );

        verify(userRepository).findByEmail(EMAIL);
    }

    // TEST 15 - Normalized email lookup

    @Test
    @DisplayName("TC-15: Normalize email during lookup")
    void shouldNormalizeEmailBeforeLookup() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(existingUser));

        User result = userService.findByEmail(
                "  TEST@FINTRACK.EXAMPLE  "
        );

        assertSame(existingUser, result);

        assertEquals(EMAIL, result.getEmail());

        verify(userRepository).findByEmail(EMAIL);
    }

    // TEST 16 - User not found

    @Test
    @DisplayName("TC-16: Reject nonexistent user lookup")
    void shouldThrowExceptionWhenUserNotFound() {

        String unknownEmail = "unknown@fintrack.example";

        when(userRepository.findByEmail(unknownEmail))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> userService.findByEmail(
                                unknownEmail
                        )
                );

        assertEquals(
                "User not found.",
                exception.getMessage()
        );

        verify(userRepository).findByEmail(unknownEmail);
    }

    // TEST 17 - Real BCrypt hashing

    @Test
    @DisplayName("TC-17: Generate real BCrypt hash")
    void shouldGenerateRealBCryptPasswordHash() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String encodedPassword =
                encoder.encode(RAW_PASSWORD);

        assertNotNull(encodedPassword);

        assertNotEquals(RAW_PASSWORD, encodedPassword);

        assertEquals(60, encodedPassword.length());

        assertTrue(
                encodedPassword.startsWith("$2a$")
                        || encodedPassword.startsWith("$2b$")
                        || encodedPassword.startsWith("$2y$")
        );
    }

    // TEST 18 - Correct password matching

    @Test
    @DisplayName("TC-18: Match correct BCrypt password")
    void shouldMatchCorrectPasswordUsingBCrypt() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String encodedPassword =
                encoder.encode(RAW_PASSWORD);

        assertTrue(
                encoder.matches(
                        RAW_PASSWORD,
                        encodedPassword
                )
        );
    }

    // TEST 19 - Incorrect password rejection

    @Test
    @DisplayName("TC-19: Reject incorrect BCrypt password")
    void shouldRejectIncorrectPasswordUsingBCrypt() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String encodedPassword =
                encoder.encode(RAW_PASSWORD);

        assertFalse(
                encoder.matches(
                        "IncorrectPassword@123",
                        encodedPassword
                )
        );
    }

    // TEST 20 - Unique BCrypt salts

    @Test
    @DisplayName("TC-20: Generate unique BCrypt hashes")
    void shouldGenerateUniqueBCryptHashes() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String firstHash = encoder.encode(RAW_PASSWORD);

        String secondHash = encoder.encode(RAW_PASSWORD);

        assertNotEquals(firstHash, secondHash);

        assertTrue(
                encoder.matches(RAW_PASSWORD, firstHash)
        );

        assertTrue(
                encoder.matches(RAW_PASSWORD, secondHash)
        );
    }

    // HELPER - Valid registration DTO

    private RegistrationDto createValidRegistrationDto() {

        return createRegistrationDto(
                NAME,
                EMAIL,
                RAW_PASSWORD,
                RAW_PASSWORD
        );
    }

    // HELPER - Create registration DTO

    private RegistrationDto createRegistrationDto(
            String name,
            String email,
            String password,
            String confirmPassword
    ) {

        RegistrationDto dto = new RegistrationDto();

        dto.setName(name);
        dto.setEmail(email);
        dto.setPassword(password);
        dto.setConfirmPassword(confirmPassword);

        return dto;
    }

    // HELPER - Mock successful registration

    private void mockSuccessfulRegistration(
            String email,
            String password
    ) {

        when(userRepository.existsByEmail(email))
                .thenReturn(false);

        when(passwordEncoder.encode(password))
                .thenReturn(ENCODED_PASSWORD);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {

                    User savedUser =
                            invocation.getArgument(0);

                    savedUser.setId(100L);

                    return savedUser;
                });
    }

    // HELPER - Capture saved user

    private User captureSavedUser() {

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertNotNull(savedUser);

        return savedUser;
    }
}