
package com.expensetracker.controller.api;

import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;
import com.expensetracker.exception.GlobalApiExceptionHandler;
import com.expensetracker.service.IncomeService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Income REST API Tests")
class IncomeRestControllerTest {

    @Mock
    private IncomeService incomeService;

    @Mock
    private UserService userService;

    @InjectMocks
    private IncomeRestController incomeRestController;

    private MockMvc mockMvc;

    private User user;

    private User anotherUser;

    private Principal principal;

    private Income income;

    private static final String BASE_URL =
            "/api/v1/incomes";

    private static final String TEST_EMAIL =
            "income-api@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Income API User";

    private static final LocalDate TEST_DATE =
            LocalDate.of(2098, 1, 15);

    private static final String VALID_JSON = """
            {
                "source": "Monthly Salary",
                "amount": 45000.00,
                "category": "Salary",
                "date": "2098-01-15",
                "description": "January monthly salary"
            }
            """;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        user = createUser(
                1L,
                TEST_NAME,
                TEST_EMAIL
        );

        anotherUser = createUser(
                2L,
                "Another Income User",
                "another-income@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        income = createIncome(
                101L,
                "Monthly Salary",
                "45000.00",
                "Salary",
                TEST_DATE,
                "January monthly salary",
                user
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(incomeRestController)
                .setControllerAdvice(
                        new GlobalApiExceptionHandler()
                )
                .build();
    }

    // ==========================================
    // TC-01: GET ALL INCOMES
    // ==========================================

    @Test
    @DisplayName("TC-01: Get all income records")
    void shouldGetAllIncomes() throws Exception {

        mockCurrentUser();

        when(incomeService.getAllIncomes(user))
                .thenReturn(List.of(income));

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$").isArray())

                .andExpect(jsonPath("$.length()")
                        .value(1))

                .andExpect(jsonPath("$[0].id")
                        .value(101))

                .andExpect(jsonPath("$[0].source")
                        .value("Monthly Salary"));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(incomeService)
                .getAllIncomes(user);

        verifyNoMoreInteractions(
                userService,
                incomeService
        );
    }

    // ==========================================
    // TC-02: JSON RESPONSE STRUCTURE
    // ==========================================

    @Test
    @DisplayName("TC-02: Verify income JSON structure")
    void shouldReturnCorrectJsonStructure()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getAllIncomes(user))
                .thenReturn(List.of(income));

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$[0].id")
                        .value(101))

                .andExpect(jsonPath("$[0].source")
                        .value("Monthly Salary"))

                .andExpect(jsonPath("$[0].amount")
                        .value(45000.00))

                .andExpect(jsonPath("$[0].category")
                        .value("Salary"))

                .andExpect(jsonPath("$[0].date")
                        .exists())

                .andExpect(jsonPath("$[0].description")
                        .value("January monthly salary"));
    }

    // ==========================================
    // TC-03: EMPTY INCOME LIST
    // ==========================================

    @Test
    @DisplayName("TC-03: Return empty income list")
    void shouldReturnEmptyIncomeList()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getAllIncomes(user))
                .thenReturn(List.of());

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$").isArray())

                .andExpect(jsonPath("$.length()")
                        .value(0));

        verify(incomeService)
                .getAllIncomes(user);
    }

    // ==========================================
    // TC-04: MULTIPLE INCOME RECORDS
    // ==========================================

    @Test
    @DisplayName("TC-04: Return multiple income records")
    void shouldReturnMultipleIncomeRecords()
            throws Exception {

        Income freelanceIncome = createIncome(
                102L,
                "Java Development",
                "12000.00",
                "Freelancing",
                LocalDate.of(2098, 1, 20),
                "Freelance project payment",
                user
        );

        Income rentalIncome = createIncome(
                103L,
                "House Rent",
                "8000.00",
                "Rental",
                LocalDate.of(2098, 1, 25),
                "Monthly rental income",
                user
        );

        mockCurrentUser();

        when(incomeService.getAllIncomes(user))
                .thenReturn(
                        List.of(
                                rentalIncome,
                                freelanceIncome,
                                income
                        )
                );

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.length()")
                        .value(3))

                .andExpect(jsonPath("$[0].id")
                        .value(103))

                .andExpect(jsonPath("$[0].category")
                        .value("Rental"))

                .andExpect(jsonPath("$[1].id")
                        .value(102))

                .andExpect(jsonPath("$[1].category")
                        .value("Freelancing"))

                .andExpect(jsonPath("$[2].id")
                        .value(101))

                .andExpect(jsonPath("$[2].category")
                        .value("Salary"));

        verify(incomeService)
                .getAllIncomes(user);
    }

    // ==========================================
    // TC-05: SENSITIVE INFORMATION PROTECTION
    // ==========================================

    @Test
    @DisplayName("TC-05: Do not expose sensitive user information")
    void shouldProtectSensitiveInformation()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getAllIncomes(user))
                .thenReturn(List.of(income));

        when(incomeService.getIncomeById(101L, user))
                .thenReturn(income);

        mockMvc.perform(listRequest())

                .andExpect(status().isOk())

                .andExpect(jsonPath("$[0].user")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$[0].userId")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$[0].password")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$[0].email")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$[0].role")
                        .doesNotHaveJsonPath());

        mockMvc.perform(singleRequest(101L))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.user")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.userId")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.email")
                        .doesNotHaveJsonPath())

                .andExpect(jsonPath("$.role")
                        .doesNotHaveJsonPath());
    }

    // ==========================================
    // TC-06: GET INCOME BY ID
    // ==========================================

    @Test
    @DisplayName("TC-06: Get income by ID")
    void shouldGetIncomeById()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getIncomeById(
                101L,
                user
        )).thenReturn(income);

        mockMvc.perform(singleRequest(101L))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101))

                .andExpect(jsonPath("$.source")
                        .value("Monthly Salary"))

                .andExpect(jsonPath("$.amount")
                        .value(45000.00))

                .andExpect(jsonPath("$.category")
                        .value("Salary"))

                .andExpect(jsonPath("$.date")
                        .exists())

                .andExpect(jsonPath("$.description")
                        .value("January monthly salary"));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(incomeService)
                .getIncomeById(101L, user);

        verifyNoMoreInteractions(
                userService,
                incomeService
        );
    }

    // ==========================================
    // TC-07: INCOME NOT FOUND
    // ==========================================

    @Test
    @DisplayName("TC-07: Return structured 404 error")
    void shouldReturnNotFoundForMissingIncome()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getIncomeById(
                999L,
                user
        )).thenThrow(incomeNotFound());

        expectApiError(

                mockMvc.perform(singleRequest(999L)),

                404,

                "Not Found",

                "Income not found",

                BASE_URL + "/999"
        );

        verify(incomeService)
                .getIncomeById(999L, user);
    }

    // ==========================================
    // TC-08: INVALID INCOME ID
    // ==========================================

    @Test
    @DisplayName("TC-08: Reject nonnumeric and overflowing IDs")
    void shouldRejectInvalidIncomeId()
            throws Exception {

        for (String invalidId :
                List.of(
                        "abc",
                        "1.5",
                        "9223372036854775808"
                )) {

            String path =
                    BASE_URL + "/" + invalidId;

            expectApiError(

                    mockMvc.perform(
                            get(path)
                                    .principal(principal)
                    ),

                    400,

                    "Bad Request",

                    "Invalid value for parameter: id",

                    path
            );
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-09: CREATE VALID INCOME
    // ==========================================

    @Test
    @DisplayName("TC-09: Create valid income")
    void shouldCreateValidIncome()
            throws Exception {

        mockCreateIncome();

        mockMvc.perform(createRequest(VALID_JSON))

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.id")
                        .value(101))

                .andExpect(jsonPath("$.source")
                        .value("Monthly Salary"))

                .andExpect(jsonPath("$.amount")
                        .value(45000.00))

                .andExpect(jsonPath("$.category")
                        .value("Salary"))

                .andExpect(jsonPath("$.description")
                        .value("January monthly salary"))

                .andExpect(jsonPath("$.user")
                        .doesNotHaveJsonPath());

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        verify(incomeService)
                .saveIncome(
                        captor.capture(),
                        eq(user)
                );

        Income submitted = captor.getValue();

        assertEquals(
                "Monthly Salary",
                submitted.getSource()
        );

        assertMoney(
                "45000.00",
                submitted.getAmount()
        );

        assertEquals(
                "Salary",
                submitted.getCategory()
        );

        assertEquals(
                TEST_DATE,
                submitted.getDate()
        );

        assertEquals(
                "January monthly salary",
                submitted.getDescription()
        );

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verifyNoMoreInteractions(
                userService,
                incomeService
        );
    }

    // ==========================================
    // TC-10: LOCATION RESPONSE HEADER
    // ==========================================

    @Test
    @DisplayName("TC-10: Return correct Location header")
    void shouldReturnCorrectLocationHeader()
            throws Exception {

        mockCreateIncome();

        mockMvc.perform(createRequest(VALID_JSON))

                .andExpect(status().isCreated())

                .andExpect(header().string(
                        "Location",
                        BASE_URL + "/101"
                ))

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$.id")
                        .value(101));
    }

    // ==========================================
    // TC-11: TRIM SOURCE AND DESCRIPTION
    // ==========================================

    @Test
    @DisplayName("TC-11: Trim income source and description")
    void shouldTrimIncomeSourceAndDescription()
            throws Exception {

        mockCreateIncome();

        String request = VALID_JSON

                .replace(
                        "Monthly Salary",
                        "   Monthly Salary   "
                )

                .replace(
                        "January monthly salary",
                        "   January monthly salary   "
                );

        mockMvc.perform(createRequest(request))

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.source")
                        .value("Monthly Salary"))

                .andExpect(jsonPath("$.description")
                        .value("January monthly salary"));

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        verify(incomeService)
                .saveIncome(
                        captor.capture(),
                        eq(user)
                );

        assertEquals(
                "Monthly Salary",
                captor.getValue().getSource()
        );

        assertEquals(
                "January monthly salary",
                captor.getValue().getDescription()
        );
    }

    // ==========================================
    // TC-12: INVALID INCOME SOURCE
    // ==========================================

    @Test
    @DisplayName("TC-12: Reject missing or invalid income source")
    void shouldRejectInvalidIncomeSource()
            throws Exception {

        List<String> invalidRequests = List.of(

                VALID_JSON.replace(
                        "\"source\": \"Monthly Salary\",",
                        ""
                ),

                VALID_JSON.replace(
                        "\"Monthly Salary\"",
                        "null"
                ),

                VALID_JSON.replace(
                        "Monthly Salary",
                        ""
                ),

                VALID_JSON.replace(
                        "Monthly Salary",
                        "   "
                ),

                VALID_JSON.replace(
                        "Monthly Salary",
                        "A".repeat(151)
                )
        );

        for (String request : invalidRequests) {

            expectValidationError(

                    mockMvc.perform(
                            createRequest(request)
                    ),

                    "source",

                    BASE_URL
            );
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-13: INVALID INCOME AMOUNT
    // ==========================================

    @Test
    @DisplayName("TC-13: Reject invalid income amounts")
    void shouldRejectInvalidIncomeAmount()
            throws Exception {

        for (String amount :
                List.of(
                        "0",
                        "-100.00",
                        "0.001",
                        "45000.123",
                        "1000000000000.00",
                        "null"
                )) {

            String request = VALID_JSON.replace(
                    "45000.00",
                    amount
            );

            expectValidationError(

                    mockMvc.perform(
                            createRequest(request)
                    ),

                    "amount",

                    BASE_URL
            );
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-14: INCOME CATEGORY VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-14: Validate income category allowlist")
    void shouldValidateIncomeCategories()
            throws Exception {

        for (String category :
                List.of(
                        "InvalidCategory",
                        "Food",
                        "salary",
                        "SALARY",
                        "",
                        "   "
                )) {

            String request = VALID_JSON.replace(
                    "\"category\": \"Salary\"",
                    "\"category\": \"" + category + "\""
            );

            expectValidationError(

                    mockMvc.perform(
                            createRequest(request)
                    ),

                    "category",

                    BASE_URL
            );
        }

        verifyNoServiceInteractions();

        mockCreateIncome();

        for (String category :
                List.of(
                        "Salary",
                        "Freelancing",
                        "Business",
                        "Investment",
                        "Rental",
                        "Gift",
                        "Other"
                )) {

            String request = VALID_JSON.replace(
                    "\"category\": \"Salary\"",
                    "\"category\": \"" + category + "\""
            );

            mockMvc.perform(createRequest(request))

                    .andExpect(status().isCreated())

                    .andExpect(jsonPath("$.category")
                            .value(category));
        }

        verify(incomeService, times(7))
                .saveIncome(
                        any(Income.class),
                        eq(user)
                );

        verify(userService, times(7))
                .findByEmail(TEST_EMAIL);
    }

    // ==========================================
    // TC-15: DATE VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-15: Reject missing and invalid dates")
    void shouldRejectInvalidIncomeDate()
            throws Exception {

        String missingDate = VALID_JSON.replace(
                "\"date\": \"2098-01-15\",",
                ""
        );

        expectValidationError(

                mockMvc.perform(
                        createRequest(missingDate)
                ),

                "date",

                BASE_URL
        );

        String nullDate = VALID_JSON.replace(
                "\"2098-01-15\"",
                "null"
        );

        expectValidationError(

                mockMvc.perform(
                        createRequest(nullDate)
                ),

                "date",

                BASE_URL
        );

        for (String invalidDate :
                List.of(
                        "invalid-date",
                        "2098-13-01",
                        "2098-01-32"
                )) {

            String request = VALID_JSON.replace(
                    "2098-01-15",
                    invalidDate
            );

            expectApiError(

                    mockMvc.perform(
                            createRequest(request)
                    ),

                    400,

                    "Bad Request",

                    "Invalid or missing JSON request body.",

                    BASE_URL
            );
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-16: DESCRIPTION LENGTH VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-16: Validate description length boundary")
    void shouldValidateDescriptionLength()
            throws Exception {

        String invalidRequest = VALID_JSON.replace(
                "January monthly salary",
                "A".repeat(501)
        );

        expectValidationError(

                mockMvc.perform(
                        createRequest(invalidRequest)
                ),

                "description",

                BASE_URL
        ).andExpect(jsonPath(
                "$.validationErrors.description"
        ).value(
                "Description cannot exceed 500 characters"
        ));

        verifyNoServiceInteractions();

        mockCreateIncome();

        String validDescription =
                "A".repeat(500);

        String validRequest = VALID_JSON.replace(
                "January monthly salary",
                validDescription
        );

        mockMvc.perform(createRequest(validRequest))

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.description")
                        .value(validDescription));

        verify(incomeService)
                .saveIncome(
                        any(Income.class),
                        eq(user)
                );
    }

    // ==========================================
    // TC-17: OPTIONAL DESCRIPTION
    // ==========================================

    @Test
    @DisplayName("TC-17: Handle optional income description")
    void shouldHandleOptionalDescription()
            throws Exception {

        mockCreateIncome();

        String missingDescription = VALID_JSON.replace(

                ",\n    \"description\": "
                        + "\"January monthly salary\"",

                ""
        );

        String nullDescription = VALID_JSON.replace(
                "\"January monthly salary\"",
                "null"
        );

        String blankDescription = VALID_JSON.replace(
                "January monthly salary",
                "   "
        );

        mockMvc.perform(
                        createRequest(missingDescription)
                )

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.description")
                        .doesNotExist());

        mockMvc.perform(
                        createRequest(nullDescription)
                )

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.description")
                        .doesNotExist());

        mockMvc.perform(
                        createRequest(blankDescription)
                )

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.description")
                        .value(""));

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        verify(incomeService, times(3))
                .saveIncome(
                        captor.capture(),
                        eq(user)
                );

        List<Income> submitted =
                captor.getAllValues();

        assertNull(
                submitted.get(0).getDescription()
        );

        assertNull(
                submitted.get(1).getDescription()
        );

        assertEquals(
                "",
                submitted.get(2).getDescription()
        );
    }

    // ==========================================
    // TC-18: MISSING REQUIRED FIELDS
    // ==========================================

    @Test
    @DisplayName("TC-18: Return required field validation errors")
    void shouldRejectMissingRequiredFields()
            throws Exception {

        expectApiError(

                mockMvc.perform(createRequest("{}")),

                400,

                "Validation Failed",

                "Please provide valid request data.",

                BASE_URL

        )

                .andExpect(jsonPath(
                        "$.validationErrors.source"
                ).exists())

                .andExpect(jsonPath(
                        "$.validationErrors.amount"
                ).exists())

                .andExpect(jsonPath(
                        "$.validationErrors.category"
                ).exists())

                .andExpect(jsonPath(
                        "$.validationErrors.date"
                ).exists());

        String missingAmount = VALID_JSON.replace(
                "\"amount\": 45000.00,",
                ""
        );

        expectValidationError(

                mockMvc.perform(
                        createRequest(missingAmount)
                ),

                "amount",

                BASE_URL
        );

        String missingCategory = VALID_JSON.replace(
                "\"category\": \"Salary\",",
                ""
        );

        expectValidationError(

                mockMvc.perform(
                        createRequest(missingCategory)
                ),

                "category",

                BASE_URL
        );

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-19: MALFORMED JSON REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-19: Return structured malformed JSON errors")
    void shouldRejectMalformedJson()
            throws Exception {

        for (String invalidJson :
                List.of(
                        "",
                        "{\"source\":",
                        "{\"amount\": not-a-number}",
                        "[1, 2, 3]"
                )) {

            expectApiError(

                    mockMvc.perform(
                            createRequest(invalidJson)
                    ),

                    400,

                    "Bad Request",

                    "Invalid or missing JSON request body.",

                    BASE_URL
            );
        }

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-20: UPDATE EXISTING INCOME
    // ==========================================

    @Test
    @DisplayName("TC-20: Update existing income")
    void shouldUpdateExistingIncome()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getIncomeById(
                101L,
                user
        )).thenReturn(income);

        when(incomeService.saveIncome(
                same(income),
                eq(user)
        )).thenReturn(income);

        String updateJson = """
                {
                    "source": "  Java Freelance Project  ",
                    "amount": 25000.00,
                    "category": "Freelancing",
                    "date": "2098-01-25",
                    "description": "  Updated project payment  "
                }
                """;

        mockMvc.perform(
                        updateRequest(
                                101L,
                                updateJson
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101))

                .andExpect(jsonPath("$.source")
                        .value("Java Freelance Project"))

                .andExpect(jsonPath("$.amount")
                        .value(25000.00))

                .andExpect(jsonPath("$.category")
                        .value("Freelancing"))

                .andExpect(jsonPath("$.description")
                        .value("Updated project payment"))

                .andExpect(jsonPath("$.user")
                        .doesNotHaveJsonPath());

        assertEquals(
                Long.valueOf(101L),
                income.getId()
        );

        assertEquals(
                "Java Freelance Project",
                income.getSource()
        );

        assertMoney(
                "25000.00",
                income.getAmount()
        );

        assertEquals(
                "Freelancing",
                income.getCategory()
        );

        assertEquals(
                LocalDate.of(2098, 1, 25),
                income.getDate()
        );

        assertEquals(
                "Updated project payment",
                income.getDescription()
        );

        assertSame(
                user,
                income.getUser()
        );

        InOrder order = inOrder(
                userService,
                incomeService
        );

        order.verify(userService)
                .findByEmail(TEST_EMAIL);

        order.verify(incomeService)
                .getIncomeById(101L, user);

        order.verify(incomeService)
                .saveIncome(income, user);

        verifyNoMoreInteractions(
                userService,
                incomeService
        );
    }

    // ==========================================
    // TC-21: UPDATE NONEXISTENT INCOME
    // ==========================================

    @Test
    @DisplayName("TC-21: Reject update of nonexistent income")
    void shouldRejectUpdateOfMissingIncome()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getIncomeById(
                999L,
                user
        )).thenThrow(incomeNotFound());

        expectApiError(

                mockMvc.perform(
                        updateRequest(
                                999L,
                                VALID_JSON
                        )
                ),

                404,

                "Not Found",

                "Income not found",

                BASE_URL + "/999"
        );

        verify(incomeService)
                .getIncomeById(999L, user);

        verify(incomeService, never())
                .saveIncome(
                        any(Income.class),
                        any(User.class)
                );
    }

    // ==========================================
    // TC-22: INVALID UPDATE REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-22: Reject invalid income update")
    void shouldRejectInvalidUpdateRequest()
            throws Exception {

        String path = BASE_URL + "/101";

        String invalidSource = VALID_JSON.replace(
                "Monthly Salary",
                "   "
        );

        expectValidationError(

                mockMvc.perform(
                        updateRequest(
                                101L,
                                invalidSource
                        )
                ),

                "source",

                path
        );

        String invalidAmount = VALID_JSON.replace(
                "45000.00",
                "-500"
        );

        expectValidationError(

                mockMvc.perform(
                        updateRequest(
                                101L,
                                invalidAmount
                        )
                ),

                "amount",

                path
        );

        String invalidCategory = VALID_JSON.replace(
                "\"category\": \"Salary\"",
                "\"category\": \"Invalid\""
        );

        expectValidationError(

                mockMvc.perform(
                        updateRequest(
                                101L,
                                invalidCategory
                        )
                ),

                "category",

                path
        );

        expectApiError(

                mockMvc.perform(
                        updateRequest(
                                101L,
                                "{\"source\":"
                        )
                ),

                400,

                "Bad Request",

                "Invalid or missing JSON request body.",

                path
        );

        verifyNoServiceInteractions();
    }

    // ==========================================
    // TC-23: DELETE EXISTING INCOME
    // ==========================================

    @Test
    @DisplayName("TC-23: Delete existing income")
    void shouldDeleteExistingIncome()
            throws Exception {

        mockCurrentUser();

        mockMvc.perform(
                        delete(BASE_URL + "/101")
                                .principal(principal)
                )

                .andExpect(status().isNoContent())

                .andExpect(content().string(""));

        verify(userService)
                .findByEmail(TEST_EMAIL);

        verify(incomeService)
                .deleteIncome(101L, user);

        verifyNoMoreInteractions(
                userService,
                incomeService
        );
    }

    // ==========================================
    // TC-24: DELETE NONEXISTENT INCOME
    // ==========================================

    @Test
    @DisplayName("TC-24: Reject deletion of nonexistent income")
    void shouldRejectDeleteOfMissingIncome()
            throws Exception {

        mockCurrentUser();

        doThrow(incomeNotFound())

                .when(incomeService)

                .deleteIncome(
                        999L,
                        user
                );

        expectApiError(

                mockMvc.perform(
                        delete(BASE_URL + "/999")
                                .principal(principal)
                ),

                404,

                "Not Found",

                "Income not found",

                BASE_URL + "/999"
        );

        verify(incomeService)
                .deleteIncome(999L, user);
    }

    // ==========================================
    // TC-25: AUTHENTICATED USER ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-25: Protect authenticated user identity")
    void shouldProtectUserSpecificIncomes()
            throws Exception {

        mockCurrentUser();

        when(incomeService.getAllIncomes(user))
                .thenReturn(List.of(income));

        when(incomeService.getIncomeById(
                101L,
                user
        )).thenReturn(income);

        when(incomeService.saveIncome(
                any(Income.class),
                eq(user)
        )).thenAnswer(invocation -> {

            Income submitted =
                    invocation.getArgument(0);

            assertTrue(
                    submitted.getUser() == null
                            || submitted.getUser() == user
            );

            if (submitted.getId() == null) {

                submitted.setId(102L);
            }

            submitted.setUser(user);

            return submitted;
        });

        // Attempt identity override during listing.

        mockMvc.perform(
                        maliciousRequest(
                                listRequest()
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$[0].id")
                        .value(101))

                .andExpect(jsonPath("$[0].user")
                        .doesNotHaveJsonPath());

        // Attempt identity override during retrieval.

        mockMvc.perform(
                        maliciousRequest(
                                singleRequest(101L)
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101));

        // Attempt identity override during creation.

        mockMvc.perform(
                        maliciousRequest(
                                createRequest(VALID_JSON)
                        )
                )

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.id")
                        .value(102));

        // Attempt identity override during update.

        mockMvc.perform(
                        maliciousRequest(
                                updateRequest(
                                        101L,
                                        VALID_JSON
                                )
                        )
                )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(101));

        // Attempt identity override during deletion.

        mockMvc.perform(
                        maliciousRequest(
                                delete(BASE_URL + "/101")
                                        .principal(principal)
                        )
                )

                .andExpect(status().isNoContent());

        verify(userService, times(5))
                .findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(
                        anotherUser.getEmail()
                );

        verify(incomeService)
                .getAllIncomes(user);

        verify(incomeService, times(2))
                .getIncomeById(101L, user);

        verify(incomeService, times(2))
                .saveIncome(
                        any(Income.class),
                        eq(user)
                );

        verify(incomeService)
                .deleteIncome(101L, user);

        verify(incomeService, never())
                .getAllIncomes(anotherUser);

        verify(incomeService, never())
                .getIncomeById(
                        anyLong(),
                        eq(anotherUser)
                );

        verify(incomeService, never())
                .saveIncome(
                        any(Income.class),
                        eq(anotherUser)
                );

        verify(incomeService, never())
                .deleteIncome(
                        anyLong(),
                        eq(anotherUser)
                );

        verifyNoMoreInteractions(
                userService,
                incomeService
        );
    }

    // ==========================================
    // HELPER: MOCK AUTHENTICATED USER
    // ==========================================

    private void mockCurrentUser() {

        when(userService.findByEmail(TEST_EMAIL))
                .thenReturn(user);
    }

    // ==========================================
    // HELPER: MOCK CREATE INCOME
    // ==========================================

    private void mockCreateIncome() {

        mockCurrentUser();

        when(incomeService.saveIncome(
                any(Income.class),
                eq(user)
        )).thenAnswer(invocation -> {

            Income submitted =
                    invocation.getArgument(0);

            assertNull(
                    submitted.getId()
            );

            assertNull(
                    submitted.getUser()
            );

            submitted.setId(101L);

            submitted.setUser(user);

            return submitted;
        });
    }

    // ==========================================
    // HELPER: CREATE USER
    // ==========================================

    private User createUser(
            Long id,
            String name,
            String email
    ) {

        User result = new User();

        result.setId(id);

        result.setName(name);

        result.setEmail(email);

        result.setPassword(
                "test-encoded-password"
        );

        result.setRole("ROLE_USER");

        return result;
    }

    // ==========================================
    // HELPER: CREATE INCOME
    // ==========================================

    private Income createIncome(
            Long id,
            String source,
            String amount,
            String category,
            LocalDate date,
            String description,
            User owner
    ) {

        Income result = new Income();

        result.setId(id);

        result.setSource(source);

        result.setAmount(
                new BigDecimal(amount)
        );

        result.setCategory(category);

        result.setDate(date);

        result.setDescription(description);

        result.setUser(owner);

        return result;
    }

    // ==========================================
    // HELPER: LIST REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder listRequest() {

        return get(BASE_URL)

                .principal(principal)

                .accept(MediaType.APPLICATION_JSON);
    }

    // ==========================================
    // HELPER: SINGLE INCOME REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder singleRequest(
            Long id
    ) {

        return get(BASE_URL + "/" + id)

                .principal(principal)

                .accept(MediaType.APPLICATION_JSON);
    }

    // ==========================================
    // HELPER: CREATE REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder createRequest(
            String json
    ) {

        return post(BASE_URL)

                .principal(principal)

                .contentType(MediaType.APPLICATION_JSON)

                .accept(MediaType.APPLICATION_JSON)

                .content(json);
    }

    // ==========================================
    // HELPER: UPDATE REQUEST
    // ==========================================

    private MockHttpServletRequestBuilder updateRequest(
            Long id,
            String json
    ) {

        return put(BASE_URL + "/" + id)

                .principal(principal)

                .contentType(MediaType.APPLICATION_JSON)

                .accept(MediaType.APPLICATION_JSON)

                .content(json);
    }

    // ==========================================
    // HELPER: MALICIOUS IDENTITY PARAMETERS
    // ==========================================

    private MockHttpServletRequestBuilder maliciousRequest(
            MockHttpServletRequestBuilder request
    ) {

        return request

                .param("userId", "2")

                .param("user.id", "2")

                .param(
                        "email",
                        anotherUser.getEmail()
                )

                .param(
                        "user.email",
                        anotherUser.getEmail()
                )

                .param(
                        "userName",
                        anotherUser.getName()
                )

                .param("role", "ROLE_ADMIN")

                .param("user.role", "ROLE_ADMIN");
    }

    // ==========================================
    // HELPER: INCOME NOT FOUND
    // ==========================================

    private ResponseStatusException incomeNotFound() {

        return new ResponseStatusException(

                HttpStatus.NOT_FOUND,

                "Income not found"
        );
    }

    // ==========================================
    // HELPER: ASSERT STRUCTURED API ERROR
    // ==========================================

    private ResultActions expectApiError(
            ResultActions result,
            int expectedStatus,
            String expectedError,
            String expectedMessage,
            String expectedPath
    ) throws Exception {

        return result

                .andExpect(status().is(expectedStatus))

                .andExpect(content()
                        .contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        ))

                .andExpect(jsonPath("$.timestamp")
                        .exists())

                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))

                .andExpect(jsonPath("$.error")
                        .value(expectedError))

                .andExpect(jsonPath("$.message")
                        .value(expectedMessage))

                .andExpect(jsonPath("$.path")
                        .value(expectedPath))

                .andExpect(jsonPath("$.validationErrors")
                        .isMap());
    }

    // ==========================================
    // HELPER: ASSERT VALIDATION ERROR
    // ==========================================

    private ResultActions expectValidationError(
            ResultActions result,
            String field,
            String path
    ) throws Exception {

        return expectApiError(

                result,

                400,

                "Validation Failed",

                "Please provide valid request data.",

                path

        ).andExpect(jsonPath(

                "$.validationErrors." + field

        ).exists());
    }

    // ==========================================
    // HELPER: VERIFY NO SERVICE INTERACTIONS
    // ==========================================

    private void verifyNoServiceInteractions() {

        verifyNoInteractions(

                userService,

                incomeService
        );
    }

    // ==========================================
    // HELPER: ASSERT MONEY
    // ==========================================

    private void assertMoney(
            String expected,
            BigDecimal actual
    ) {

        assertNotNull(actual);

        assertEquals(

                0,

                new BigDecimal(expected)
                        .compareTo(actual),

                "Expected: " + expected
                        + ", Actual: " + actual
        );
    }
}
