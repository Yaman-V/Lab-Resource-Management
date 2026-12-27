package com.lab.reservations;

import com.lab.common.GlobalExceptionHandler.ApiError;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lab/reservations")
@PreAuthorize("hasAnyRole('LAB_ADMIN', 'SYSTEM_ADMIN')")
public class ReservationDecisionController {
    private final ReservationDecisionService decisions;

    public ReservationDecisionController(ReservationDecisionService decisions) {
        this.decisions = decisions;
    }

    public record RejectRequest(@NotBlank String reason) {}

    public record Decision(Long id, ReservationStatus status, String rejectionReason) {
        static Decision from(Reservation r) {
            return new Decision(r.getId(), r.getStatus(), r.getRejectionReason());
        }
    }

    @PostMapping("/{id}/approve")
    public Decision approve(@PathVariable Long id, Authentication auth) {
        return Decision.from(decisions.approve(id, auth.getName()));
    }

    @PostMapping("/{id}/reject")
    public Decision reject(@PathVariable Long id, @Valid @RequestBody RejectRequest request,
                           Authentication auth) {
        return Decision.from(decisions.reject(id, auth.getName(), request.reason()));
    }

    @ExceptionHandler(ReservationConflictException.class)
    ResponseEntity<ApiError> conflict(ReservationConflictException ex) {
        return conflict("RESERVATION_CONFLICT", ex.getMessage());
    }

    /** RV-4: the database constraint is the last guard against two approved overlaps. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> overlap(DataIntegrityViolationException ex) {
        String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
        return cause.contains("no_overlap_approved")
                ? conflict("RESERVATION_OVERLAP", "Another approved reservation overlaps this time")
                : conflict("CONFLICT", "The request conflicts with existing data");
    }

    private ResponseEntity<ApiError> conflict(String code, String message) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(code, message, List.of()));
    }
}
