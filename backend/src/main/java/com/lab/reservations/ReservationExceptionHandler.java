package com.lab.reservations;

import com.lab.common.GlobalExceptionHandler.ApiError;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Lives in this package so the shared GlobalExceptionHandler does not need to change. */
@RestControllerAdvice
public class ReservationExceptionHandler {

    @ExceptionHandler(ReservationRequestException.class)
    ResponseEntity<ApiError> badRequest(ReservationRequestException ex) {
        return ResponseEntity.badRequest()
                .body(new ApiError("RESERVATION_REQUEST", ex.getMessage(), List.of()));
    }

    @ExceptionHandler(ReservationConflictException.class)
    ResponseEntity<ApiError> conflict(ReservationConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("RESERVATION_CONFLICT", ex.getMessage(), List.of()));
    }
}
