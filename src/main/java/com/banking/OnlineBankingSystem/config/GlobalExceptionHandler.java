package com.banking.OnlineBankingSystem.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Global exception handler returning consistent JSON error responses ({"error": "..."})
 * instead of raw stack traces or empty error bodies.
 *
 * @RestControllerAdvice: Acts like a global try/catch around every @RestController
 * (customerController, AdminController, loginController) and routes any thrown
 * exception to the matching @ExceptionHandler method to return clean JSON.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // @ExceptionHandler: Runs this method automatically whenever AuthenticationException is thrown anywhere in a controller.
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, String>> handleAuthenticationException(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid username or password."));
    }

    // @ExceptionHandler: Runs this method when the client sends broken or missing JSON in the request body.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleMalformedJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "Malformed or missing JSON request body."));
    }

    // @ExceptionHandler: Runs this method when input validation throws IllegalArgumentException, returning 400 with {"error": "..."}.
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", ex.getMessage()));
    }
}
