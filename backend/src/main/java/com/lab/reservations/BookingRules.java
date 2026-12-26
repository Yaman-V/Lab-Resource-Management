package com.lab.reservations;

import java.time.Duration;
import java.time.LocalDateTime;

/** Rules that depend only on the requested times, so they are easy to test. */
final class BookingRules {
    private BookingRules() {}

    static void check(LocalDateTime start, LocalDateTime end, LocalDateTime now,
                      int slotMinutes, int maxHours) {
        if (!end.isAfter(start)) {
            throw new ReservationRequestException("End time must be after start time");
        }
        if (start.isBefore(now)) {
            throw new ReservationRequestException("Start time cannot be in the past");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new ReservationRequestException("A booking must start and end on the same day");
        }
        if (!onSlot(start, slotMinutes) || !onSlot(end, slotMinutes)) {
            throw new ReservationRequestException("Times must be in " + slotMinutes + "-minute steps");
        }
        if (Duration.between(start, end).compareTo(Duration.ofHours(maxHours)) > 0) {
            throw new ReservationRequestException("A booking cannot be longer than " + maxHours + " hours");
        }
    }

    private static boolean onSlot(LocalDateTime time, int slotMinutes) {
        return time.getMinute() % slotMinutes == 0 && time.getSecond() == 0 && time.getNano() == 0;
    }
}
