
package com.expensetracker.controller;

import com.expensetracker.dto.RegistrationDto;
import com.expensetracker.entity.User;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import org.springframework.web.servlet.view.InternalResourceViewResolver;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Auth Controller Tests")
class AuthControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    private LocalValidatorFactoryBean validator;

    private static final String TEST_NAME =
            "FinTrack Test User";

    private static final String TEST_EMAIL =
            "auth-test@fintrack.example";

    private static final String TEST_PASSWORD =
            "TestPassword123";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        validator = new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        InternalResourceViewResolver viewResolver =
                new InternalResourceViewResolver();

        viewResolver.setPrefix("/templates/");

        viewResolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .setValidator(validator)
                .setViewResolvers(viewResolver)
                .build();
    }

    @AfterEach
    void tearDown() {

        if (validator != null) {
            validator.close();
        }
    }

    // ==========================================
    // TC-01: LOGIN PAGE
    // ==========================================

    @Test
    @DisplayName("TC-01: Display login page successfully")
    void shouldDisplayLoginPage() throws Exception {

        mockMvc.perform(
                        get("/login")
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("login")
                )
                .andExpect(
                        forwardedUrl(
                                "/templates/login.html"
                        )
                );

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-02: LOGIN ERROR PARAMETER
    // ==========================================

    @Test
    @DisplayName("TC-02: Display login page with error parameter")
    void shouldDisplayLoginPageWithError()
            throws Exception {

        mockMvc.perform(
                        get("/login")
                                .param("error", "")
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("login")
                )
                .andExpect(
                        result -> assertNotNull(
                                result.getRequest()
                                        .getParameter("error")
                        )
                );

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-03: LOGOUT PARAMETER
    // ==========================================

    @Test
    @DisplayName("TC-03: Display login page with logout parameter")
    void shouldDisplayLoginPageWithLogout()
            throws Exception {

        mockMvc.perform(
                        get("/login")
                                .param("logout", "")
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("login")
                )
                .andExpect(
                        result -> assertNotNull(
                                result.getRequest()
                                        .getParameter("logout")
                        )
                );

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-04: REGISTRATION PAGE
    // ==========================================

    @Test
    @DisplayName("TC-04: Display registration page successfully")
    void shouldDisplayRegistrationPage()
            throws Exception {

        mockMvc.perform(
                        get("/register")
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attributeExists("user")
                )
                .andExpect(
                        forwardedUrl(
                                "/templates/register.html"
                        )
                );

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-05: REGISTRATION MODEL ATTRIBUTE
    // ==========================================

    @Test
    @DisplayName("TC-05: Provide empty RegistrationDto in model")
    void shouldProvideRegistrationDtoInModel()
            throws Exception {

        mockMvc.perform(
                        get("/register")
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(result -> {

                    assertNotNull(
                            result.getModelAndView()
                    );

                    Object modelAttribute =
                            result.getModelAndView()
                                    .getModel()
                                    .get("user");

                    RegistrationDto registrationDto =
                            assertInstanceOf(
                                    RegistrationDto.class,
                                    modelAttribute
                            );

                    assertAll(
                            () -> assertNull(
                                    registrationDto.getName()
                            ),

                            () -> assertNull(
                                    registrationDto.getEmail()
                            ),

                            () -> assertNull(
                                    registrationDto.getPassword()
                            ),

                            () -> assertNull(
                                    registrationDto.getConfirmPassword()
                            )
                    );
                });

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-06: SUCCESSFUL REGISTRATION
    // ==========================================

    @Test
    @DisplayName("TC-06: Register user with valid form data")
    void shouldRegisterUserSuccessfully()
            throws Exception {

        User registeredUser = createRegisteredUser();

        when(
                userService.registerUser(
                        any(RegistrationDto.class)
                )
        ).thenReturn(registeredUser);

        mockMvc.perform(
                        validRegistrationRequest()
                )
                .andExpect(
                        status().is3xxRedirection()
                )
                .andExpect(
                        redirectedUrl(
                                "/login?registered"
                        )
                );

        ArgumentCaptor<RegistrationDto> captor =
                ArgumentCaptor.forClass(
                        RegistrationDto.class
                );

        verify(
                userService,
                times(1)
        ).registerUser(
                captor.capture()
        );

        RegistrationDto submittedDto =
                captor.getValue();

        assertAll(
                () -> assertEquals(
                        TEST_NAME,
                        submittedDto.getName()
                ),

                () -> assertEquals(
                        TEST_EMAIL,
                        submittedDto.getEmail()
                ),

                () -> assertEquals(
                        TEST_PASSWORD,
                        submittedDto.getPassword()
                ),

                () -> assertEquals(
                        TEST_PASSWORD,
                        submittedDto.getConfirmPassword()
                )
        );

        verifyNoMoreInteractions(userService);
    }

    // ==========================================
    // TC-07: REGISTRATION SUCCESS REDIRECT
    // ==========================================

    @Test
    @DisplayName("TC-07: Redirect to login after registration")
    void shouldRedirectToLoginAfterRegistration()
            throws Exception {

        when(
                userService.registerUser(
                        any(RegistrationDto.class)
                )
        ).thenReturn(
                createRegisteredUser()
        );

        mockMvc.perform(
                        validRegistrationRequest()
                )
                .andExpect(
                        status().isFound()
                )
                .andExpect(
                        view().name(
                                "redirect:/login?registered"
                        )
                )
                .andExpect(
                        redirectedUrl(
                                "/login?registered"
                        )
                )
                .andExpect(
                        header().string(
                                "Location",
                                "/login?registered"
                        )
                );

        verify(
                userService,
                times(1)
        ).registerUser(
                any(RegistrationDto.class)
        );
    }

    // ==========================================
    // TC-08: EMPTY NAME VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-08: Reject empty registration name")
    void shouldRejectEmptyName()
            throws Exception {

        mockMvc.perform(
                        registrationRequest(
                                "",
                                TEST_EMAIL,
                                TEST_PASSWORD,
                                TEST_PASSWORD
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attributeHasFieldErrors(
                                "user",
                                "name"
                        )
                )
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "user",
                                "name",
                                "NotBlank"
                        )
                );

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-09: EMPTY EMAIL VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-09: Reject empty registration email")
    void shouldRejectEmptyEmail()
            throws Exception {

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                "",
                                TEST_PASSWORD,
                                TEST_PASSWORD
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attributeHasFieldErrors(
                                "user",
                                "email"
                        )
                )
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "user",
                                "email",
                                "NotBlank"
                        )
                );

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-10: INVALID EMAIL VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-10: Reject invalid email address")
    void shouldRejectInvalidEmail()
            throws Exception {

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                "invalid-email",
                                TEST_PASSWORD,
                                TEST_PASSWORD
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attributeHasFieldErrors(
                                "user",
                                "email"
                        )
                )
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "user",
                                "email",
                                "Email"
                        )
                );

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-11: EMPTY PASSWORD VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-11: Reject empty registration password")
    void shouldRejectEmptyPassword()
            throws Exception {

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                TEST_EMAIL,
                                "",
                                TEST_PASSWORD
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attributeHasFieldErrors(
                                "user",
                                "password"
                        )
                )
                .andExpect(result -> {

                    assertNotNull(
                            result.getModelAndView()
                    );

                    Object bindingResult =
                            result.getModelAndView()
                                    .getModel()
                                    .get(
                                        "org.springframework.validation.BindingResult.user"
                                    );

                    org.springframework.validation.BindingResult errors =
                            assertInstanceOf(
                                    org.springframework.validation.BindingResult.class,
                                    bindingResult
                            );

                    assertTrue(
                            errors.getFieldErrors("password")
                                    .stream()
                                    .anyMatch(error ->
                                            "NotBlank".equals(
                                                    error.getCode()
                                            )
                                    )
                    );
                });

        verifyNoInteractions(userService);
    }

    // ==========================================
    // TC-12: PASSWORD LENGTH VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-12: Validate password length boundaries")
    void shouldValidatePasswordLengthBoundaries()
            throws Exception {

        // Minimum length is 8 characters.
        // A 7-character password must be rejected.

        String shortPassword = "A".repeat(7);

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                TEST_EMAIL,
                                shortPassword,
                                shortPassword
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "user",
                                "password",
                                "Size"
                        )
                );

        // Maximum length is 72 characters.
        // A 73-character password must be rejected.

        String longPassword = "A".repeat(73);

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                TEST_EMAIL,
                                longPassword,
                                longPassword
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attributeHasFieldErrorCode(
                                "user",
                                "password",
                                "Size"
                        )
                );

        verifyNoInteractions(userService);

        // Verify that both valid boundaries
        // reach the registration service.

        when(
                userService.registerUser(
                        any(RegistrationDto.class)
                )
        ).thenReturn(
                createRegisteredUser()
        );

        String minimumPassword = "A".repeat(8);

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                TEST_EMAIL,
                                minimumPassword,
                                minimumPassword
                        )
                )
                .andExpect(
                        status().is3xxRedirection()
                )
                .andExpect(
                        redirectedUrl("/login?registered")
                );

        String maximumPassword = "A".repeat(72);

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                TEST_EMAIL,
                                maximumPassword,
                                maximumPassword
                        )
                )
                .andExpect(
                        status().is3xxRedirection()
                )
                .andExpect(
                        redirectedUrl("/login?registered")
                );

        verify(
                userService,
                times(2)
        ).registerUser(
                any(RegistrationDto.class)
        );
    }

    // ==========================================
    // TC-13: PASSWORD MISMATCH
    // ==========================================

    @Test
    @DisplayName("TC-13: Handle mismatched passwords")
    void shouldHandleMismatchedPasswords()
            throws Exception {

        when(
                userService.registerUser(
                        any(RegistrationDto.class)
                )
        ).thenThrow(
                new IllegalArgumentException(
                        "Passwords do not match."
                )
        );

        mockMvc.perform(
                        registrationRequest(
                                TEST_NAME,
                                TEST_EMAIL,
                                TEST_PASSWORD,
                                "DifferentPassword123"
                        )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attribute(
                                "error",
                                "Passwords do not match."
                        )
                )
                .andExpect(
                        model().attributeHasNoErrors(
                                "user"
                        )
                );

        ArgumentCaptor<RegistrationDto> captor =
                ArgumentCaptor.forClass(
                        RegistrationDto.class
                );

        verify(userService)
                .registerUser(
                        captor.capture()
                );

        RegistrationDto submittedDto =
                captor.getValue();

        assertNotEquals(
                submittedDto.getPassword(),
                submittedDto.getConfirmPassword()
        );
    }

    // ==========================================
    // TC-14: DUPLICATE EMAIL
    // ==========================================

    @Test
    @DisplayName("TC-14: Handle duplicate email registration")
    void shouldHandleDuplicateEmail()
            throws Exception {

        when(
                userService.registerUser(
                        any(RegistrationDto.class)
                )
        ).thenThrow(
                new IllegalArgumentException(
                        "Email is already registered."
                )
        );

        mockMvc.perform(
                        validRegistrationRequest()
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attribute(
                                "error",
                                "Email is already registered."
                        )
                )
                .andExpect(
                        model().attributeExists("user")
                )
                .andExpect(
                        model().attributeHasNoErrors(
                                "user"
                        )
                );

        verify(
                userService,
                times(1)
        ).registerUser(
                any(RegistrationDto.class)
        );

        verifyNoMoreInteractions(userService);
    }

    // ==========================================
    // TC-15: DATABASE INTEGRITY VIOLATION
    // ==========================================

    @Test
    @DisplayName("TC-15: Handle database integrity violation safely")
    void shouldHandleDatabaseIntegrityViolation()
            throws Exception {

        when(
                userService.registerUser(
                        any(RegistrationDto.class)
                )
        ).thenThrow(
                new DataIntegrityViolationException(
                        "Internal database constraint violation"
                )
        );

        mockMvc.perform(
                        validRegistrationRequest()
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        view().name("register")
                )
                .andExpect(
                        model().attribute(
                                "error",
                                "Unable to register. Email may already exist."
                        )
                )
                .andExpect(
                        model().attributeExists("user")
                )
                .andExpect(
                        model().attributeHasNoErrors(
                                "user"
                        )
                )
                .andExpect(result -> {

                    assertNotNull(
                            result.getModelAndView()
                    );

                    Object errorMessage =
                            result.getModelAndView()
                                    .getModel()
                                    .get("error");

                    assertNotNull(errorMessage);

                    assertFalse(
                            errorMessage.toString()
                                    .contains(
                                            "Internal database constraint violation"
                                    )
                    );
                });

        verify(
                userService,
                times(1)
        ).registerUser(
                any(RegistrationDto.class)
        );

        verifyNoMoreInteractions(userService);
    }

    // ==========================================
    // HELPER: BUILD REGISTRATION REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder registrationRequest(
            String name,
            String email,
            String password,
            String confirmPassword
    ) {

        return post("/register")
                .contentType(
                        "application/x-www-form-urlencoded"
                )
                .param(
                        "name",
                        name
                )
                .param(
                        "email",
                        email
                )
                .param(
                        "password",
                        password
                )
                .param(
                        "confirmPassword",
                        confirmPassword
                );
    }

    // ==========================================
    // HELPER: VALID REGISTRATION REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder validRegistrationRequest() {

        return registrationRequest(
                TEST_NAME,
                TEST_EMAIL,
                TEST_PASSWORD,
                TEST_PASSWORD
        );
    }

    // ==========================================
    // HELPER: MOCK REGISTERED USER
    // ==========================================

    private User createRegisteredUser() {

        User user = new User();

        user.setId(1L);

        user.setName(TEST_NAME);

        user.setEmail(TEST_EMAIL);

        user.setPassword(
                "test-encoded-password"
        );

        user.setRole("ROLE_USER");

        return user;
    }
}
