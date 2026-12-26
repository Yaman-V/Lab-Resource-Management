package com.lab.search;

import com.lab.common.GlobalExceptionHandler.ApiError;
import java.util.List;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Query parameters that fail to convert (e.g. type=SPACESHIP) say "invalid value" instead of naming Java classes. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackageClasses = SearchExceptionHandler.class)
class SearchExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalidCriteria(MethodArgumentNotValidException ex) {
        List<String> details = ex.getFieldErrors().stream()
                .map(f -> f.getField() + ": " + (f.isBindingFailure() ? "invalid value" : f.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION", "Invalid input", details));
    }
}
