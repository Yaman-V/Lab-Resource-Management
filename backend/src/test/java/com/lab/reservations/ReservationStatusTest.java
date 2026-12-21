package com.lab.reservations;

import static com.lab.reservations.ReservationStatus.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ReservationStatusTest {
    @Test
    void pendingCanBeDecidedOrCancelled() {
        assertTrue(PENDING_APPROVAL.canTransitionTo(APPROVED));
        assertTrue(PENDING_APPROVAL.canTransitionTo(REJECTED));
        assertTrue(PENDING_APPROVAL.canTransitionTo(CANCELLED));
        assertFalse(PENDING_APPROVAL.canTransitionTo(COMPLETED));
    }

    @Test
    void finalStatusesNeverChange() {
        for (ReservationStatus from : new ReservationStatus[] {REJECTED, CANCELLED, COMPLETED}) {
            for (ReservationStatus to : ReservationStatus.values()) {
                assertFalse(from.canTransitionTo(to));
            }
        }
    }
}
