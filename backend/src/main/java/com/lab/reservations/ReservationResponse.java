package com.lab.reservations;

import java.time.LocalDateTime;

public record ReservationResponse(Long id, Long resourceId, LocalDateTime startTime, LocalDateTime endTime,
                                  String purpose, ReservationStatus status) {
    static ReservationResponse from(Reservation r) {
        return new ReservationResponse(r.getId(), r.getResourceId(), r.getStartTime(), r.getEndTime(),
                r.getPurpose(), r.getStatus());
    }
}
