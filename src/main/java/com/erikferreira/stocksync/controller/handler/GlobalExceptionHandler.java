package com.erikferreira.stocksync.controller.handler;

import com.erikferreira.stocksync.config.security.exceptions.CryptoException;
import com.erikferreira.stocksync.service.exceptions.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.security.core.AuthenticationException;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidSortException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidSort(InvalidSortException ex) {
        return ResponseEntity.badRequest().body(createErrorResponse(
                "Validation error", "Unsupported sort field", 400));
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(createErrorResponse(
                "Validation error", "Invalid request parameter", 400));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(createErrorResponse(
                "Validation error", "Invalid request body", 400));
    }

    @ExceptionHandler(jakarta.validation.ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(jakarta.validation.ConstraintViolationException ex) {
        return ResponseEntity.badRequest().body(createErrorResponse("Validation error",
                "Invalid request parameters", 400));
    }

    @ExceptionHandler(PublicationValidationException.class)
    public ResponseEntity<Map<String, Object>> handlePublicationValidation(PublicationValidationException ex) {
        var body = createErrorResponse("Publication rejected", ex.getMessage(), 400);
        body.put("issues", ex.getIssues());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(PublicationConflictException.class)
    public ResponseEntity<Map<String, Object>> handlePublicationConflict(PublicationConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                createErrorResponse("Publication conflict", ex.getMessage(), 409));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFoundException(ResourceNotFoundException ex) {
        Map<String, Object> response = createErrorResponse(
                "Resource not found",
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(MarketplaceListingNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleMarketplaceListingNotFoundException(
            MarketplaceListingNotFoundException ex) {
        Map<String, Object> response = createErrorResponse(
                "Marketplace listing not found",
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(MarketplaceListingAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleMarketplaceListingAlreadyExistsException(
            MarketplaceListingAlreadyExistsException ex) {
        Map<String, Object> response = createErrorResponse(
                "Marketplace listing already exists",
                ex.getMessage(),
                HttpStatus.CONFLICT.value()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleUsernameAlreadyExistsException(
            UsernameAlreadyExistsException ex) {
        Map<String, Object> response = createErrorResponse(
                "Username already exists",
                ex.getMessage(),
                HttpStatus.CONFLICT.value()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(MarketplaceIntegrationException.class)
    public ResponseEntity<Map<String, Object>> handleMarketplaceIntegrationException(
            MarketplaceIntegrationException ex) {
        log.error("Marketplace integration failed", ex);
        Map<String, Object> response = createErrorResponse(
                "Marketplace integration error",
                ex.getMessage(),
                HttpStatus.BAD_GATEWAY.value()
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);
    }

    @ExceptionHandler(InvalidQuantityException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidQuantityException(InvalidQuantityException ex) {
        Map<String, Object> response = createErrorResponse(
                "Invalid quantity",
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(InvalidSalesChannelException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidSalesChannelException(InvalidSalesChannelException ex) {
        Map<String, Object> response = createErrorResponse(
                "Invalid sales channel",
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(InvalidMovementOriginException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidMovementOriginException(InvalidMovementOriginException ex) {
        Map<String, Object> response = createErrorResponse(
                "Invalid movement origin",
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
    @ExceptionHandler(InvalidSyncEventException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidSyncEventException(InvalidSyncEventException ex) {
        Map<String, Object> response = createErrorResponse(
                "Invalid sync event",
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuthenticationException() {
        Map<String, Object> response = createErrorResponse(
                "Authentication failed",
                "Invalid username or password",
                HttpStatus.UNAUTHORIZED.value()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCurrentPasswordException(
            InvalidCurrentPasswordException ex) {
        Map<String, Object> response = createErrorResponse(
                "Invalid current password",
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<Map<String, Object>> handleInsufficientStockException(InsufficientStockException ex) {
        Map<String, Object> response = createErrorResponse(
                "Insufficient stock",
                ex.getMessage(),
                HttpStatus.CONFLICT.value()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(InvalidOrderStatusException.class)
    public ResponseEntity<Map<String, Object>> InvalidOrderStatusException(InvalidOrderStatusException ex) {
        Map<String, Object> response = createErrorResponse(
                "Invalid OrderStatus",
                ex.getMessage(),
                HttpStatus.CONFLICT.value()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(DatabaseException.class)
    public ResponseEntity<Map<String, Object>> handleDatabaseException(DatabaseException ex) {
        Map<String, Object> response = createErrorResponse(
                "Database error",
                ex.getMessage(),
                HttpStatus.CONFLICT.value()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMessage());

        Map<String, Object> response = createErrorResponse(
                "Data integrity violation",
                "The operation violates a database constraint (duplicate value or related records)",
                HttpStatus.CONFLICT.value()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(CredentialNotAuthorizedException.class)
    public ResponseEntity<Map<String, Object>> handleCredentialNotAuthorizedException(CredentialNotAuthorizedException ex) {
        Map<String, Object> response = createErrorResponse(
                "Credential not authorized",
                ex.getMessage(),
                HttpStatus.CONFLICT.value()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(CryptoException.class)
    public ResponseEntity<Map<String, Object>> handleCryptoException(CryptoException ex) {
        log.error("Crypto operation failed", ex);

        Map<String, Object> response = createErrorResponse(
                "Internal server error",
                "An unexpected error occurred while processing sensitive data",
                HttpStatus.INTERNAL_SERVER_ERROR.value()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Unexpected error", ex);
        Map<String, Object> response = createErrorResponse(
                "Internal server error",
                "An unexpected error occurred",
                HttpStatus.INTERNAL_SERVER_ERROR.value()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

        List<Map<String, String>> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> Map.of(
                        "field", fe.getField(),
                        "message", fe.isBindingFailure() || fe.getDefaultMessage() == null
                                ? "Invalid value" : fe.getDefaultMessage()
                ))
                .toList();

        Map<String, Object> response = createErrorResponse(
                "Validation error",
                "One or more fields are invalid",
                HttpStatus.BAD_REQUEST.value()
        );
        response.put("errors", fieldErrors);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    private Map<String, Object> createErrorResponse(String title, String message, int status) {
        Map<String, Object> response = new HashMap<>();
        response.put("title", title);
        response.put("message", message);
        response.put("status", status);
        response.put("timestamp", Instant.now());
        return response;
    }
}
