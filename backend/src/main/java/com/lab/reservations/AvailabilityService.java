package com.lab.reservations;

import java.time.LocalDateTime;

public interface AvailabilityService {
    /** true if the resource is AVAILABLE, inside operating hours, has no approved reservation and no maintenance overlapping [start, end) */
    boolean isAvailable(Long resourceId, LocalDateTime start, LocalDateTime end);
}
