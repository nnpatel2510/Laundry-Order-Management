package com.nishantpatel.laundry.api;

import com.nishantpatel.laundry.api.ApiDtos.ErrorView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorView> handleStatus(
            ResponseStatusException exception, HttpServletRequest request) {
        return build(exception.getStatusCode().value(), exception.getReason(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorView> handleInvalidArguments(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Request validation failed");

        return build(400, message, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ErrorView> handleConstraintViolation(
            ConstraintViolationException exception, HttpServletRequest request) {
        return build(400, exception.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorView> handleAccessDenied(
            AccessDeniedException exception, HttpServletRequest request) {
        return build(403, "You do not have permission to perform this action", request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorView> handleUnexpected(
            Exception exception, HttpServletRequest request) {
        return build(500, "An unexpected server error occurred", request);
    }

    private ResponseEntity<ErrorView> build(
            int statusCode, String message, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(statusCode);
        ErrorView error = new ErrorView(
                Instant.now(),
                statusCode,
                status.getReasonPhrase(),
                message,
                request.getRequestURI());

        return ResponseEntity.status(statusCode).body(error);
    }
}
