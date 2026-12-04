
package com.expensetracker.service;

import com.expensetracker.entity.User;
import com.expensetracker.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Custom User Details Service Tests")
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    private User testUser;

    private static final Long USER_ID = 1L;

    private static final String USER_NAME =
            "FinTrack Test User";

    private static final String USER_EMAIL =
            "security@fintrack.example";

    private static final String RAW_PASSWORD =
            "FinTrack@Test123";

    private static final String ENCODED_PASSWORD =
            new BCryptPasswordEncoder(4)
                    .encode(RAW_PASSWORD);

    private static final String USER_ROLE =
            "ROLE_USER";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        testUser = createUser(
                USER_ID,
                USER_NAME,
                USER_EMAIL,
                ENCODED_PASSWORD,
                USER_ROLE
        );
    }

    // ==========================================
    // TC-01: LOAD EXISTING REGISTERED USER
    // ==========================================

    @Test
    @DisplayName("TC-01: Load existing registered user")
    void shouldLoadExistingRegisteredUser() {

        mockExistingUser();

        UserDetails userDetails =
                customUserDetailsService
                        .loadUserByUsername(USER_EMAIL);

        assertNotNull(userDetails);

        assertAll(

                "Verify loaded authentication details",

                () -> assertEquals(
                        USER_EMAIL,
                        userDetails.getUsername()
                ),

                () -> assertEquals(
                        ENCODED_PASSWORD,
                        userDetails.getPassword()
                ),

                () -> assertEquals(
                        List.of(USER_ROLE),
                        getAuthorities(userDetails)
                ),

                () -> assertTrue(
                        userDetails.isEnabled()
                )
        );

        verify(userRepository, times(1))
                .findByEmail(USER_EMAIL);

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-02: EMAIL AS USERNAME
    // ==========================================

    @Test
    @DisplayName("TC-02: Use stored email as security username")
    void shouldUseEmailAsSecurityUsername() {

        mockExistingUser();

        UserDetails userDetails =
                customUserDetailsService
                        .loadUserByUsername(USER_EMAIL);

        assertEquals(
                testUser.getEmail(),
                userDetails.getUsername()
        );

        assertNotEquals(
                testUser.getName(),
                userDetails.getUsername()
        );

        assertNotEquals(
                testUser.getId().toString(),
                userDetails.getUsername()
        );

        verify(userRepository)
                .findByEmail(USER_EMAIL);

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-03: PRESERVE ENCODED PASSWORD
    // ==========================================

    @Test
    @DisplayName("TC-03: Preserve stored BCrypt password")
    void shouldPreserveEncodedPassword() {

        mockExistingUser();

        UserDetails userDetails =
                customUserDetailsService
                        .loadUserByUsername(USER_EMAIL);

        assertNotNull(
                userDetails.getPassword()
        );

        assertEquals(
                ENCODED_PASSWORD,
                userDetails.getPassword()
        );

        assertEquals(
                testUser.getPassword(),
                userDetails.getPassword()
        );

        assertNotEquals(
                RAW_PASSWORD,
                userDetails.getPassword()
        );

        BCryptPasswordEncoder passwordEncoder =
                new BCryptPasswordEncoder();

        assertTrue(
                passwordEncoder.matches(
                        RAW_PASSWORD,
                        userDetails.getPassword()
                )
        );

        assertFalse(
                passwordEncoder.matches(
                        "IncorrectPassword123",
                        userDetails.getPassword()
                )
        );

        verify(userRepository)
                .findByEmail(USER_EMAIL);

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-04: DEFAULT ROLE_USER AUTHORITY
    // ==========================================

    @Test
    @DisplayName("TC-04: Map default ROLE_USER authority")
    void shouldMapDefaultUserAuthority() {

        User defaultUser = new User();

        defaultUser.setId(2L);

        defaultUser.setName("Default Role User");

        defaultUser.setEmail(
                "default@fintrack.example"
        );

        defaultUser.setPassword(
                ENCODED_PASSWORD
        );

        assertEquals(
                "ROLE_USER",
                defaultUser.getRole()
        );

        when(
                userRepository.findByEmail(
                        defaultUser.getEmail()
                )
        ).thenReturn(
                Optional.of(defaultUser)
        );

        UserDetails userDetails =
                customUserDetailsService
                        .loadUserByUsername(
                                defaultUser.getEmail()
                        );

        List<String> authorities =
                getAuthorities(userDetails);

        assertEquals(
                1,
                authorities.size()
        );

        assertEquals(
                List.of("ROLE_USER"),
                authorities
        );

        assertFalse(
                authorities.contains("ROLE_ADMIN")
        );

        assertFalse(
                authorities.contains("ROLE_ROLE_USER")
        );

        verify(userRepository)
                .findByEmail(defaultUser.getEmail());

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-05: STORED CUSTOM ROLE MAPPING
    // ==========================================

    @Test
    @DisplayName("TC-05: Preserve stored custom authority")
    void shouldPreserveStoredCustomAuthority() {

        User customRoleUser = createUser(
                3L,
                "Custom Role Test User",
                "custom-role@fintrack.example",
                ENCODED_PASSWORD,
                "ROLE_ADMIN"
        );

        when(
                userRepository.findByEmail(
                        customRoleUser.getEmail()
                )
        ).thenReturn(
                Optional.of(customRoleUser)
        );

        UserDetails userDetails =
                customUserDetailsService
                        .loadUserByUsername(
                                customRoleUser.getEmail()
                        );

        List<String> authorities =
                getAuthorities(userDetails);

        assertEquals(
                List.of("ROLE_ADMIN"),
                authorities
        );

        assertFalse(
                authorities.contains("ROLE_USER")
        );

        assertFalse(
                authorities.contains("ROLE_ROLE_ADMIN")
        );

        assertEquals(
                customRoleUser.getEmail(),
                userDetails.getUsername()
        );

        verify(userRepository)
                .findByEmail(customRoleUser.getEmail());

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-06: UNREGISTERED EMAIL
    // ==========================================

    @Test
    @DisplayName("TC-06: Reject unregistered email")
    void shouldRejectUnregisteredEmail() {

        String unknownEmail =
                "unknown@fintrack.example";

        when(
                userRepository.findByEmail(unknownEmail)
        ).thenReturn(
                Optional.empty()
        );

        UsernameNotFoundException exception =
                assertThrows(

                        UsernameNotFoundException.class,

                        () -> customUserDetailsService
                                .loadUserByUsername(
                                        unknownEmail
                                )
                );

        assertEquals(
                "Invalid email or password.",
                exception.getMessage()
        );

        assertFalse(
                exception.getMessage()
                        .contains(unknownEmail)
        );

        verify(userRepository, times(1))
                .findByEmail(unknownEmail);

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-07: UPPERCASE EMAIL NORMALIZATION
    // ==========================================

    @Test
    @DisplayName("TC-07: Normalize uppercase email")
    void shouldNormalizeUppercaseEmail() {

        String uppercaseEmail =
                "SECURITY@FINTRACK.EXAMPLE";

        mockExistingUser();

        UserDetails userDetails =
                customUserDetailsService
                        .loadUserByUsername(
                                uppercaseEmail
                        );

        assertEquals(
                USER_EMAIL,
                userDetails.getUsername()
        );

        assertEquals(
                ENCODED_PASSWORD,
                userDetails.getPassword()
        );

        verify(userRepository, times(1))
                .findByEmail(USER_EMAIL);

        verify(userRepository, never())
                .findByEmail(uppercaseEmail);

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-08: WHITESPACE AND MIXED CASE
    // ==========================================

    @Test
    @DisplayName("TC-08: Normalize whitespace and mixed-case email")
    void shouldNormalizeWhitespaceAndMixedCaseEmail() {

        List<String> emailVariants = List.of(

                "  security@fintrack.example  ",

                "Security@FinTrack.Example",

                "  SECURITY@FINTRACK.EXAMPLE  ",

                "\tSecurity@FinTrack.Example\n"
        );

        mockExistingUser();

        for (String emailVariant : emailVariants) {

            UserDetails userDetails =
                    customUserDetailsService
                            .loadUserByUsername(
                                    emailVariant
                            );

            assertEquals(
                    USER_EMAIL,
                    userDetails.getUsername()
            );

            assertEquals(
                    ENCODED_PASSWORD,
                    userDetails.getPassword()
            );

            assertEquals(
                    List.of(USER_ROLE),
                    getAuthorities(userDetails)
            );

            verify(userRepository, never())
                    .findByEmail(emailVariant);
        }

        verify(
                userRepository,
                times(emailVariants.size())
        ).findByEmail(USER_EMAIL);

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-09: ACCOUNT AND CREDENTIAL STATUS
    // ==========================================

    @Test
    @DisplayName("TC-09: Verify account and credential status flags")
    void shouldReturnDefaultAccountStatusFlags() {

        mockExistingUser();

        UserDetails userDetails =
                customUserDetailsService
                        .loadUserByUsername(USER_EMAIL);

        assertAll(

                "Verify default account security flags",

                () -> assertTrue(
                        userDetails.isEnabled(),
                        "Account should be enabled"
                ),

                () -> assertTrue(
                        userDetails.isAccountNonExpired(),
                        "Account should not be expired"
                ),

                () -> assertTrue(
                        userDetails.isAccountNonLocked(),
                        "Account should not be locked"
                ),

                () -> assertTrue(
                        userDetails.isCredentialsNonExpired(),
                        "Credentials should not be expired"
                )
        );

        verify(userRepository)
                .findByEmail(USER_EMAIL);

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // TC-10: READ-ONLY REPOSITORY INTERACTION
    // ==========================================

    @Test
    @DisplayName("TC-10: Load independent user details without modifying entity")
    void shouldLoadUserDetailsWithoutModifyingEntity() {

        mockExistingUser();

        UserDetails firstResult =
                customUserDetailsService
                        .loadUserByUsername(USER_EMAIL);

        UserDetails secondResult =
                customUserDetailsService
                        .loadUserByUsername(USER_EMAIL);

        assertNotNull(firstResult);

        assertNotNull(secondResult);

        assertNotSame(
                firstResult,
                secondResult
        );

        assertEquals(
                firstResult.getUsername(),
                secondResult.getUsername()
        );

        assertEquals(
                firstResult.getPassword(),
                secondResult.getPassword()
        );

        assertEquals(
                getAuthorities(firstResult),
                getAuthorities(secondResult)
        );

        // Verify original entity remains unchanged.

        assertAll(

                "Verify original database user details",

                () -> assertEquals(
                        USER_ID,
                        testUser.getId()
                ),

                () -> assertEquals(
                        USER_NAME,
                        testUser.getName()
                ),

                () -> assertEquals(
                        USER_EMAIL,
                        testUser.getEmail()
                ),

                () -> assertEquals(
                        ENCODED_PASSWORD,
                        testUser.getPassword()
                ),

                () -> assertEquals(
                        USER_ROLE,
                        testUser.getRole()
                )
        );

        verify(userRepository, times(2))
                .findByEmail(USER_EMAIL);

        verify(userRepository, never())
                .save(any(User.class));

        verify(userRepository, never())
                .delete(any(User.class));

        verify(userRepository, never())
                .deleteById(anyLong());

        verifyNoMoreInteractions(userRepository);
    }

    // ==========================================
    // HELPER: MOCK EXISTING USER
    // ==========================================

    private void mockExistingUser() {

        when(
                userRepository.findByEmail(USER_EMAIL)
        ).thenReturn(
                Optional.of(testUser)
        );
    }

    // ==========================================
    // HELPER: EXTRACT GRANTED AUTHORITIES
    // ==========================================

    private List<String> getAuthorities(
            UserDetails userDetails
    ) {

        return userDetails.getAuthorities()

                .stream()

                .map(
                        GrantedAuthority::getAuthority
                )

                .toList();
    }

    // ==========================================
    // HELPER: CREATE TEST USER
    // ==========================================

    private User createUser(

            Long id,

            String name,

            String email,

            String password,

            String role

    ) {

        User user = new User();

        user.setId(id);

        user.setName(name);

        user.setEmail(email);

        user.setPassword(password);

        user.setRole(role);

        return user;
    }
}
