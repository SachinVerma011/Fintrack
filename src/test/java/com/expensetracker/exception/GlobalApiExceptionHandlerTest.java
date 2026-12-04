
package com.expensetracker.exception;

import com.expensetracker.dto.api.ApiError;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Global API Exception Handler Tests")
class GlobalApiExceptionHandlerTest {

    private GlobalApiExceptionHandler exceptionHandler;

    @Mock
    private HttpServletRequest request;

    private static final String REQUEST_PATH =
            "/api/v1/expenses";

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        exceptionHandler =
                new GlobalApiExceptionHandler();

        when(request.getRequestURI())
                .thenReturn(REQUEST_PATH);
    }

    // ==========================================
    // TC-01: REQUEST BODY VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-01: Handle request body validation error")
    void shouldHandleRequestBodyValidationError() {

        BindingResult bindingResult =
                createBindingResult("expenseRequest");

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "title",
                        "Title is required"
                )
        );

        MethodArgumentNotValidException exception =
                createValidationException(bindingResult);

        Instant before = Instant.now();

        ResponseEntity<ApiError> response =
                exceptionHandler.handleValidation(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Validation Failed",
                "Please provide valid request data."
        );

        assertEquals(
                Map.of(
                        "title",
                        "Title is required"
                ),
                error.validationErrors()
        );

        assertFalse(
                error.timestamp().isBefore(before)
        );

        assertFalse(
                error.timestamp().isAfter(Instant.now())
        );

        verify(request).getRequestURI();
    }

    // ==========================================
    // TC-02: MULTIPLE FIELD VALIDATION ERRORS
    // ==========================================

    @Test
    @DisplayName("TC-02: Handle multiple field validation errors")
    void shouldHandleMultipleFieldValidationErrors() {

        BindingResult bindingResult =
                createBindingResult("expenseRequest");

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "title",
                        "Title is required"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "amount",
                        "Amount must be greater than zero"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "category",
                        "Invalid expense category"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "date",
                        "Date is required"
                )
        );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleValidation(
                        createValidationException(bindingResult),
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Validation Failed",
                "Please provide valid request data."
        );

        Map<String, String> errors =
                error.validationErrors();

        assertEquals(4, errors.size());

        assertEquals(
                "Title is required",
                errors.get("title")
        );

        assertEquals(
                "Amount must be greater than zero",
                errors.get("amount")
        );

        assertEquals(
                "Invalid expense category",
                errors.get("category")
        );

        assertEquals(
                "Date is required",
                errors.get("date")
        );

        assertEquals(
                List.of(
                        "title",
                        "amount",
                        "category",
                        "date"
                ),
                new ArrayList<>(errors.keySet())
        );
    }

    // ==========================================
    // TC-03: DUPLICATE FIELD ERRORS
    // ==========================================

    @Test
    @DisplayName("TC-03: Preserve first error for duplicate fields")
    void shouldPreserveFirstDuplicateFieldError() {

        BindingResult bindingResult =
                createBindingResult("expenseRequest");

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "amount",
                        "Amount is required"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "amount",
                        "Amount must be greater than zero"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "expenseRequest",
                        "title",
                        "Title is required"
                )
        );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleValidation(
                        createValidationException(bindingResult),
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Validation Failed",
                "Please provide valid request data."
        );

        assertEquals(
                2,
                error.validationErrors().size()
        );

        assertEquals(
                "Amount is required",
                error.validationErrors().get("amount")
        );

        assertEquals(
                "Title is required",
                error.validationErrors().get("title")
        );

        assertFalse(
                error.validationErrors().containsValue(
                        "Amount must be greater than zero"
                )
        );
    }

    // ==========================================
    // TC-04: GLOBAL VALIDATION ERRORS
    // ==========================================

    @Test
    @DisplayName("TC-04: Handle global and field validation errors")
    void shouldHandleGlobalValidationErrors() {

        BindingResult bindingResult =
                createBindingResult("registrationRequest");

        bindingResult.addError(
                new FieldError(
                        "registrationRequest",
                        "email",
                        "Enter a valid email address"
                )
        );

        bindingResult.addError(
                new ObjectError(
                        "registrationRequest",
                        "Passwords do not match"
                )
        );

        bindingResult.addError(
                new ObjectError(
                        "registrationRequest",
                        "Additional global validation error"
                )
        );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleValidation(
                        createValidationException(bindingResult),
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Validation Failed",
                "Please provide valid request data."
        );

        assertEquals(
                2,
                error.validationErrors().size()
        );

        assertEquals(
                "Enter a valid email address",
                error.validationErrors().get("email")
        );

        assertEquals(
                "Passwords do not match",
                error.validationErrors()
                        .get("registrationRequest")
        );

        assertEquals(
                List.of(
                        "email",
                        "registrationRequest"
                ),
                new ArrayList<>(
                        error.validationErrors().keySet()
                )
        );
    }

    // ==========================================
    // TC-05: QUERY PARAMETER BINDING ERRORS
    // ==========================================

    @Test
    @DisplayName("TC-05: Handle query parameter binding errors")
    void shouldHandleQueryParameterBindingErrors() {

        BindingResult bindingResult =
                createBindingResult("filter");

        bindingResult.addError(
                new FieldError(
                        "filter",
                        "page",
                        "Page must not be negative"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "filter",
                        "page",
                        "Duplicate page validation error"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "filter",
                        "size",
                        "Page size must be between 1 and 100"
                )
        );

        bindingResult.addError(
                new ObjectError(
                        "filter",
                        "Start date must not be after end date"
                )
        );

        bindingResult.addError(
                new ObjectError(
                        "filter",
                        "Duplicate global binding error"
                )
        );

        BindException exception =
                new BindException(bindingResult);

        ResponseEntity<ApiError> response =
                exceptionHandler.handleBinding(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Invalid Parameters",
                "Please check the request parameters."
        );

        assertEquals(
                3,
                error.validationErrors().size()
        );

        assertEquals(
                "Page must not be negative",
                error.validationErrors().get("page")
        );

        assertEquals(
                "Page size must be between 1 and 100",
                error.validationErrors().get("size")
        );

        assertEquals(
                "Start date must not be after end date",
                error.validationErrors().get("filter")
        );

        assertEquals(
                List.of("page", "size", "filter"),
                new ArrayList<>(
                        error.validationErrors().keySet()
                )
        );
    }

    // ==========================================
    // TC-06: METHOD PARAMETER VALIDATION
    // ==========================================

    @Test
    @DisplayName("TC-06: Handle method parameter validation")
    void shouldHandleMethodParameterValidation() {

        HandlerMethodValidationException exception =
                mock(HandlerMethodValidationException.class);

        ResponseEntity<ApiError> response =
                exceptionHandler.handleMethodValidation(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Validation Failed",
                "One or more request parameters are invalid."
        );

        assertTrue(
                error.validationErrors().isEmpty()
        );
    }

    // ==========================================
    // TC-07: INVALID JSON REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-07: Handle invalid or missing JSON")
    void shouldHandleInvalidJsonRequest() {

        HttpMessageNotReadableException exception =
                mock(HttpMessageNotReadableException.class);

        ResponseEntity<ApiError> response =
                exceptionHandler.handleInvalidJson(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Bad Request",
                "Invalid or missing JSON request body."
        );

        assertTrue(
                error.validationErrors().isEmpty()
        );
    }

    // ==========================================
    // TC-08: PARAMETER TYPE MISMATCH
    // ==========================================

    @Test
    @DisplayName("TC-08: Handle invalid parameter types")
    void shouldHandleParameterTypeMismatch() {

        for (String parameterName :
                List.of("id", "month", "year", "page", "size")) {

            MethodArgumentTypeMismatchException exception =
                    mock(
                            MethodArgumentTypeMismatchException.class
                    );

            when(exception.getName())
                    .thenReturn(parameterName);

            ResponseEntity<ApiError> response =
                    exceptionHandler.handleTypeMismatch(
                            exception,
                            request
                    );

            ApiError error = assertApiError(
                    response,
                    400,
                    "Bad Request",
                    "Invalid value for parameter: "
                            + parameterName
            );

            assertTrue(
                    error.validationErrors().isEmpty()
            );
        }

        verify(request, times(5))
                .getRequestURI();
    }

    // ==========================================
    // TC-09: UNAUTHORIZED REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-09: Handle unauthorized service exception")
    void shouldHandleUnauthorizedException() {

        ResponseStatusException exception =
                new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authentication is required"
                );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleResponseStatus(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                401,
                "Unauthorized",
                "Authentication is required"
        );

        assertTrue(
                error.validationErrors().isEmpty()
        );
    }

    // ==========================================
    // TC-10: FORBIDDEN REQUEST
    // ==========================================

    @Test
    @DisplayName("TC-10: Handle forbidden service exception")
    void shouldHandleForbiddenException() {

        ResponseStatusException exception =
                new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Access denied"
                );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleResponseStatus(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                403,
                "Forbidden",
                "Access denied"
        );

        assertTrue(
                error.validationErrors().isEmpty()
        );
    }

    // ==========================================
    // TC-11: RESOURCE NOT FOUND
    // ==========================================

    @Test
    @DisplayName("TC-11: Handle resource not found exceptions")
    void shouldHandleResourceNotFoundException() {

        List<String> messages = List.of(
                "Expense not found",
                "Income not found",
                "Budget not found"
        );

        for (String message : messages) {

            ResponseStatusException exception =
                    new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            message
                    );

            ResponseEntity<ApiError> response =
                    exceptionHandler.handleResponseStatus(
                            exception,
                            request
                    );

            ApiError error = assertApiError(
                    response,
                    404,
                    "Not Found",
                    message
            );

            assertTrue(
                    error.validationErrors().isEmpty()
            );
        }

        verify(request, times(3))
                .getRequestURI();
    }

    // ==========================================
    // TC-12: ILLEGAL ARGUMENT EXCEPTION
    // ==========================================

    @Test
    @DisplayName("TC-12: Handle invalid business arguments")
    void shouldHandleIllegalArgumentException() {

        String internalMessage =
                "INTERNAL_BUSINESS_VALIDATION_DETAILS";

        IllegalArgumentException exception =
                new IllegalArgumentException(
                        internalMessage
                );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleIllegalArgument(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                400,
                "Bad Request",
                "The requested operation contains invalid data."
        );

        assertTrue(
                error.validationErrors().isEmpty()
        );

        assertFalse(
                error.toString().contains(internalMessage)
        );
    }

    // ==========================================
    // TC-13: DATABASE CONSTRAINT VIOLATION
    // ==========================================

    @Test
    @DisplayName("TC-13: Handle database constraint conflicts")
    void shouldHandleDatabaseConstraintViolation() {

        String databaseDetails =
                "INTERNAL_SQL_UNIQUE_CONSTRAINT_DETAILS";

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        databaseDetails
                );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleDatabaseConflict(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                409,
                "Conflict",
                "The request conflicts with existing database records."
        );

        assertTrue(
                error.validationErrors().isEmpty()
        );

        assertFalse(
                error.toString().contains(databaseDetails)
        );
    }

    // ==========================================
    // TC-14: UNEXPECTED RUNTIME EXCEPTION
    // ==========================================

    @Test
    @DisplayName("TC-14: Handle unexpected runtime exceptions")
    void shouldHandleUnexpectedRuntimeException() {

        String internalDetails =
                "INTERNAL_RUNTIME_EXCEPTION_DETAILS";

        IllegalStateException exception =
                new IllegalStateException(
                        internalDetails
                );

        ResponseEntity<ApiError> response =
                exceptionHandler.handleGeneralException(
                        exception,
                        request
                );

        ApiError error = assertApiError(
                response,
                500,
                "Internal Server Error",
                "An unexpected error occurred. Please try again."
        );

        assertTrue(
                error.validationErrors().isEmpty()
        );

        assertFalse(
                error.toString().contains(internalDetails)
        );

        assertFalse(
                error.toString().contains(
                        "IllegalStateException"
                )
        );

        // Also verify a checked exception.

        Exception checkedException =
                new Exception(
                        "INTERNAL_CHECKED_EXCEPTION_DETAILS"
                );

        ApiError checkedError = assertApiError(
                exceptionHandler.handleGeneralException(
                        checkedException,
                        request
                ),
                500,
                "Internal Server Error",
                "An unexpected error occurred. Please try again."
        );

        assertFalse(
                checkedError.toString().contains(
                        "INTERNAL_CHECKED_EXCEPTION_DETAILS"
                )
        );

        assertTrue(
                checkedError.validationErrors().isEmpty()
        );
    }

    // ==========================================
    // TC-15: SENSITIVE ERROR INFORMATION
    // ==========================================

    @Test
    @DisplayName("TC-15: Protect internal server error information")
    void shouldProtectSensitiveErrorInformation() {

        String sensitiveMessage =
                "INTERNAL_TEST_DATABASE_CONNECTION_DETAILS";

        List<HttpStatus> serverStatuses = List.of(
                HttpStatus.INTERNAL_SERVER_ERROR,
                HttpStatus.BAD_GATEWAY,
                HttpStatus.SERVICE_UNAVAILABLE,
                HttpStatus.GATEWAY_TIMEOUT
        );

        for (HttpStatus status : serverStatuses) {

            ResponseStatusException exception =
                    new ResponseStatusException(
                            status,
                            sensitiveMessage
                    );

            ResponseEntity<ApiError> response =
                    exceptionHandler.handleResponseStatus(
                            exception,
                            request
                    );

            ApiError error = assertApiError(
                    response,
                    status.value(),
                    status.getReasonPhrase(),
                    "An unexpected error occurred."
            );

            assertTrue(
                    error.validationErrors().isEmpty()
            );

            assertFalse(
                    error.toString().contains(
                            sensitiveMessage
                    )
            );
        }

        // Verify fallback for an unknown 4xx status.

        ResponseStatusException unknownClientError =
                new ResponseStatusException(
                        HttpStatusCode.valueOf(499),
                        "Custom client error",
                        null
                );

        ApiError clientError = assertApiError(
                exceptionHandler.handleResponseStatus(
                        unknownClientError,
                        request
                ),
                499,
                "Request Failed",
                "Custom client error"
        );

        assertTrue(
                clientError.validationErrors().isEmpty()
        );

        // Verify fallback and sanitization
        // for an unknown 5xx status.

        ResponseStatusException unknownServerError =
                new ResponseStatusException(
                        HttpStatusCode.valueOf(599),
                        sensitiveMessage,
                        null
                );

        ApiError serverError = assertApiError(
                exceptionHandler.handleResponseStatus(
                        unknownServerError,
                        request
                ),
                599,
                "Request Failed",
                "An unexpected error occurred."
        );

        assertFalse(
                serverError.toString().contains(
                        sensitiveMessage
                )
        );

        assertTrue(
                serverError.validationErrors().isEmpty()
        );

        // Verify behavior when no reason is supplied.

        ResponseStatusException noReason =
                new ResponseStatusException(
                        HttpStatus.BAD_REQUEST
                );

        ApiError noReasonError = assertApiError(
                exceptionHandler.handleResponseStatus(
                        noReason,
                        request
                ),
                400,
                "Bad Request",
                null
        );

        assertNull(noReasonError.message());

        verify(request, times(7))
                .getRequestURI();
    }

    // ==========================================
    // HELPER: CREATE BINDING RESULT
    // ==========================================

    private BindingResult createBindingResult(
            String objectName
    ) {

        return new BeanPropertyBindingResult(
                new Object(),
                objectName
        );
    }

    // ==========================================
    // HELPER: CREATE VALIDATION EXCEPTION
    // ==========================================

    private MethodArgumentNotValidException
            createValidationException(
                    BindingResult bindingResult
            ) {

        MethodParameter parameter =
                mock(MethodParameter.class);

        return new MethodArgumentNotValidException(
                parameter,
                bindingResult
        );
    }

    // ==========================================
    // HELPER: ASSERT COMMON API ERROR STRUCTURE
    // ==========================================

    private ApiError assertApiError(
            ResponseEntity<ApiError> response,
            int expectedStatus,
            String expectedError,
            String expectedMessage
    ) {

        assertNotNull(response);

        assertEquals(
                expectedStatus,
                response.getStatusCode().value()
        );

        ApiError body = response.getBody();

        assertNotNull(body);

        assertAll(

                "Verify standardized API error response",

                () -> assertNotNull(
                        body.timestamp()
                ),

                () -> assertEquals(
                        expectedStatus,
                        body.status()
                ),

                () -> assertEquals(
                        expectedError,
                        body.error()
                ),

                () -> assertEquals(
                        expectedMessage,
                        body.message()
                ),

                () -> assertEquals(
                        REQUEST_PATH,
                        body.path()
                ),

                () -> assertNotNull(
                        body.validationErrors()
                )
        );

        return body;
    }
}
