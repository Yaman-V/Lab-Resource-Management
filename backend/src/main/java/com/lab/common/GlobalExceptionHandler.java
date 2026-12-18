package com.lab.common;

import com.lab.resources.ResourceNotFoundException;
import com.lab.resources.ResourceConflictException;
import com.lab.resources.ResourceRequestException;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Every error response has the shape {code, message, details}. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public record ApiError(String code, String message, List<String> details) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).toList();
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION", "Invalid input", details));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> conflict(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("CONFLICT", "The request conflicts with existing data", List.of()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> denied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiError("FORBIDDEN", "You are not allowed to do this", List.of()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<ApiError> resourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError("RESOURCE_NOT_FOUND", "Resource not found", List.of()));
    }

    @ExceptionHandler(ResourceRequestException.class)
    ResponseEntity<ApiError> resourceRequest(ResourceRequestException ex) {
        return ResponseEntity.badRequest()
                .body(new ApiError("RESOURCE_REQUEST", ex.getMessage(), List.of()));
    }

    @ExceptionHandler(ResourceConflictException.class)
    ResponseEntity<ApiError> resourceConflict(ResourceConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("RESOURCE_CONFLICT", ex.getMessage(), List.of()));
    }
}
