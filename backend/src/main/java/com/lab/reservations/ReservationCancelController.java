package com.lab.reservations;

import com.lab.common.GlobalExceptionHandler.ApiError;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
public class ReservationCancelController {
    private final ReservationCancelService cancellations;

    public ReservationCancelController(ReservationCancelService cancellations) {
        this.cancellations = cancellations;
    }

    public record Cancelled(Long id, ReservationStatus status) {}

    @PostMapping("/{id}/cancel")
    public Cancelled cancel(@PathVariable Long id, Authentication auth) {
        Reservation r = cancellations.cancel(id, auth.getName());
        return new Cancelled(r.getId(), r.getStatus());
    }

    @ExceptionHandler(ReservationConflictException.class)
    ResponseEntity<ApiError> conflict(ReservationConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("RESERVATION_CONFLICT", ex.getMessage(), List.of()));
    }
}
