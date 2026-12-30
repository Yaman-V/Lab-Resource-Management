package com.lab.resources;

import java.time.LocalDateTime;

public record ResourceReservationHistoryResponse(
        Long reservationId,
        String userName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String purpose,
        String status,
        String rejectionReason,
        LocalDateTime decidedAt) {}
