package com.lab.reservations;

import com.lab.common.GlobalExceptionHandler.ApiError;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lab/reservations")
@PreAuthorize("hasAnyRole('LAB_ADMIN', 'SYSTEM_ADMIN')")
public class ReservationCompletionController {
    private final ReservationCompletionService completions;

    public ReservationCompletionController(ReservationCompletionService completions) {
        this.completions = completions;
    }

    public record Completed(Long id, ReservationStatus status) {}

    @PostMapping("/{id}/complete")
    public Completed complete(@PathVariable Long id, Authentication auth) {
        Reservation r = completions.completeByAdmin(id, auth.getName());
        return new Completed(r.getId(), r.getStatus());
    }

    @ExceptionHandler(ReservationConflictException.class)
    ResponseEntity<ApiError> conflict(ReservationConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("RESERVATION_CONFLICT", ex.getMessage(), List.of()));
    }
}
