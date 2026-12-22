package com.tenpearls.contactmanagement.common.exception;

import com.tenpearls.contactmanagement.common.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Catches exceptions thrown anywhere in the controllers and converts them into
 * a consistent {@link ErrorResponse}. Every exception is logged here.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {
        log.warn("Resource not found: {}", ex.getMessage());
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(
            ConflictException ex, HttpServletRequest request) {
        log.warn("Conflict on {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(
            InvalidCredentialsException ex, HttpServletRequest request) {
        log.warn("Failed login attempt on {}", request.getRequestURI());
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(
            AuthenticationException ex, HttpServletRequest request) {
        // The message is generic on purpose: we never echo anything about a bad token.
        log.warn("Unauthenticated request to {}", request.getRequestURI());
        return build(HttpStatus.UNAUTHORIZED, "Authentication is required to access this resource", request, Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied to {}", request.getRequestURI());
        return build(HttpStatus.FORBIDDEN, "You do not have permission to access this resource", request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        log.warn("Validation failed for {}: fields {}", request.getRequestURI(), fieldErrors.keySet());
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request, fieldErrors);
    }

    @ExceptionHandler(FieldValidationException.class)
    public ResponseEntity<ErrorResponse> handleFieldValidation(
            FieldValidationException ex, HttpServletRequest request) {
        log.warn("Validation failed for {}: field {}", request.getRequestURI(), ex.getField());
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request, Map.of(ex.getField(), ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Unreadable request body for {}", request.getRequestURI());
        return build(HttpStatus.BAD_REQUEST, "Malformed or missing request body", request, Map.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleParameterTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        // Neither the value nor the URI is logged: for a path like /api/contacts/{id} the URI
        // contains the very value the client sent, which could be personal data (an email, say).
        log.warn("Invalid value for parameter '{}' in a {} request", ex.getName(), request.getMethod());
        return build(HttpStatus.BAD_REQUEST, "Validation failed", request,
                Map.of(ex.getName(), "has an invalid value"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(
            NoResourceFoundException ex, HttpServletRequest request) {
        log.warn("No resource found for {}", request.getRequestURI());
        return build(HttpStatus.NOT_FOUND, "The requested URL does not exist", request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        // Spring MVC reports its own client mistakes (405, 415, 406, missing parameter ...) as
        // exceptions that implement Spring's ErrorResponse interface. They already carry the right
        // status code and headers, so we keep them instead of turning them into a 500.
        // (Fully qualified name, because our own response class is also called ErrorResponse.)
        if (ex instanceof org.springframework.web.ErrorResponse frameworkError
                && frameworkError.getStatusCode().is4xxClientError()) {
            return handleFrameworkClientError(frameworkError, request);
        }
        // Full stack trace goes to the log only; the client gets a generic message.
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request, Map.of());
    }

    private ResponseEntity<ErrorResponse> handleFrameworkClientError(
            org.springframework.web.ErrorResponse frameworkError, HttpServletRequest request) {
        HttpStatusCode status = frameworkError.getStatusCode();
        String detail = frameworkError.getBody().getDetail();
        String message = detail != null ? detail : "The request could not be processed";
        log.warn("Client error {} on {} {}", status.value(), request.getMethod(), request.getRequestURI());
        return build(status, message, request, Map.of(), frameworkError.getHeaders());
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatusCode status, String message, HttpServletRequest request, Map<String, String> validationErrors) {
        return build(status, message, request, validationErrors, HttpHeaders.EMPTY);
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatusCode status,
            String message,
            HttpServletRequest request,
            Map<String, String> validationErrors,
            HttpHeaders headers) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String reason = resolved != null ? resolved.getReasonPhrase() : "Error";
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                status.value(),
                reason,
                message,
                request.getRequestURI(),
                validationErrors);
        return ResponseEntity.status(status).headers(headers).body(body);
    }
}