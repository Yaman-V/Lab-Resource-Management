package com.lab.reservations;

public enum ReservationStatus {
    PENDING_APPROVAL, APPROVED, REJECTED, CANCELLED, COMPLETED;

    /** The only place that defines which status changes are legal. */
    public boolean canTransitionTo(ReservationStatus next) {
        return switch (this) {
            case PENDING_APPROVAL -> next == APPROVED || next == REJECTED || next == CANCELLED;
            case APPROVED -> next == CANCELLED || next == COMPLETED;
            case REJECTED, CANCELLED, COMPLETED -> false;
        };
    }
}
