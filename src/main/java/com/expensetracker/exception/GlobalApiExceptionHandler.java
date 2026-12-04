
package com.expensetracker.exception;

import com.expensetracker.dto.api.ApiError;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.validation.BindException;

import org.springframework.web.bind.MethodArgumentNotValidException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(
        basePackages = "com.expensetracker.controller.api"
)
public class GlobalApiExceptionHandler {

    private static final Logger logger =

            LoggerFactory.getLogger(
                    GlobalApiExceptionHandler.class
            );

    // JSON Request Validation Errors

    @ExceptionHandler(MethodArgumentNotValidException.class)

    public ResponseEntity<ApiError> handleValidation(

            MethodArgumentNotValidException exception,

            HttpServletRequest request

    ) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult()

                .getFieldErrors()

                .forEach(error -> errors.putIfAbsent(

                        error.getField(),

                        error.getDefaultMessage()
                ));

        exception.getBindingResult()

                .getGlobalErrors()

                .forEach(error -> errors.putIfAbsent(

                        error.getObjectName(),

                        error.getDefaultMessage()
                ));

        return buildResponse(

                HttpStatus.BAD_REQUEST.value(),

                "Validation Failed",

                "Please provide valid request data.",

                request,

                errors
        );
    }

    // Query Parameter Binding Errors

    @ExceptionHandler(BindException.class)

    public ResponseEntity<ApiError> handleBinding(

            BindException exception,

            HttpServletRequest request

    ) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getFieldErrors()

                .forEach(error -> errors.putIfAbsent(

                        error.getField(),

                        error.getDefaultMessage()
                ));

        exception.getGlobalErrors()

                .forEach(error -> errors.putIfAbsent(

                        error.getObjectName(),

                        error.getDefaultMessage()
                ));

        return buildResponse(

                400,

                "Invalid Parameters",

                "Please check the request parameters.",

                request,

                errors
        );
    }

    // Method Parameter Validation

    @ExceptionHandler(HandlerMethodValidationException.class)

    public ResponseEntity<ApiError> handleMethodValidation(

            HandlerMethodValidationException exception,

            HttpServletRequest request

    ) {

        return buildResponse(

                400,

                "Validation Failed",

                "One or more request parameters are invalid.",

                request,

                Map.of()
        );
    }

    // Invalid JSON

    @ExceptionHandler(HttpMessageNotReadableException.class)

    public ResponseEntity<ApiError> handleInvalidJson(

            HttpMessageNotReadableException exception,

            HttpServletRequest request

    ) {

        return buildResponse(

                400,

                "Bad Request",

                "Invalid or missing JSON request body.",

                request,

                Map.of()
        );
    }

    // Invalid Parameter Type

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)

    public ResponseEntity<ApiError> handleTypeMismatch(

            MethodArgumentTypeMismatchException exception,

            HttpServletRequest request

    ) {

        return buildResponse(

                400,

                "Bad Request",

                "Invalid value for parameter: "
                        + exception.getName(),

                request,

                Map.of()
        );
    }

    // Existing Service Exceptions

    @ExceptionHandler(ResponseStatusException.class)

    public ResponseEntity<ApiError> handleResponseStatus(

            ResponseStatusException exception,

            HttpServletRequest request

    ) {

        int status = exception.getStatusCode().value();

        HttpStatus httpStatus = HttpStatus.resolve(status);

        String error = httpStatus != null

                ? httpStatus.getReasonPhrase()

                : "Request Failed";

        String message = status >= 500

                ? "An unexpected error occurred."

                : exception.getReason();

        return buildResponse(

                status,

                error,

                message,

                request,

                Map.of()
        );
    }

    // Invalid Business Request

    @ExceptionHandler(IllegalArgumentException.class)

    public ResponseEntity<ApiError> handleIllegalArgument(

            IllegalArgumentException exception,

            HttpServletRequest request

    ) {

        return buildResponse(

                400,

                "Bad Request",

                "The requested operation contains invalid data.",

                request,

                Map.of()
        );
    }

    // Database Constraint Errors

    @ExceptionHandler(DataIntegrityViolationException.class)

    public ResponseEntity<ApiError> handleDatabaseConflict(

            DataIntegrityViolationException exception,

            HttpServletRequest request

    ) {

        return buildResponse(

                409,

                "Conflict",

                "The request conflicts with existing database records.",

                request,

                Map.of()
        );
    }

    // Unexpected Runtime Errors

    @ExceptionHandler(Exception.class)

    public ResponseEntity<ApiError> handleGeneralException(

            Exception exception,

            HttpServletRequest request

    ) {

        logger.error("Unexpected REST API error", exception);

        return buildResponse(

                500,

                "Internal Server Error",

                "An unexpected error occurred. Please try again.",

                request,

                Map.of()
        );
    }

    // Common Error Response

    private ResponseEntity<ApiError> buildResponse(

            int status,

            String error,

            String message,

            HttpServletRequest request,

            Map<String, String> validationErrors

    ) {

        ApiError apiError = new ApiError(

                Instant.now(),

                status,

                error,

                message,

                request.getRequestURI(),

                validationErrors
        );

        return ResponseEntity

                .status(status)

                .body(apiError);
    }
}
