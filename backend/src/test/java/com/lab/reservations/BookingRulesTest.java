package com.lab.reservations;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class BookingRulesTest {
    private final LocalDateTime now = LocalDateTime.of(2027, 1, 4, 9, 0);

    @Test
    void acceptsValidSlot() {
        assertDoesNotThrow(() -> check(at(10, 0), at(14, 0)));
    }

    @Test
    void rejectsBrokenRules() {
        assertRejected(at(11, 0), at(10, 0));             // end before start
        assertRejected(at(8, 0), at(10, 0));              // in the past
        assertRejected(at(10, 0), at(11, 0).plusDays(1)); // two days
        assertRejected(at(10, 15), at(11, 0));            // not a 30-minute step
        assertRejected(at(10, 0), at(14, 30));            // longer than 4 hours
    }

    @Test
    void sameDayOnlyRefusesOvernight() {
        LocalDateTime midnight = at(0, 0).plusDays(1);
        ReservationRequestException refused = assertThrows(ReservationRequestException.class,
                () -> check(at(22, 0), midnight.plusHours(1)));
        assertEquals(BookingRules.SAME_DAY_MESSAGE, refused.getMessage());
        assertRejected(at(22, 0), midnight);
    }

    @Test
    void overnightIsAllowedUpToTheMaximumLengthWhenSameDayOnlyIsOff() {
        LocalDateTime twoAm = at(2, 0).plusDays(1);
        assertDoesNotThrow(() -> BookingRules.check(at(22, 0), twoAm, now, 30, 4, false));
        assertThrows(ReservationRequestException.class,
                () -> BookingRules.check(at(22, 0), twoAm.plusMinutes(30), now, 30, 4, false));
    }

    @Test
    void stepsFollowTheSlotLength() {
        assertDoesNotThrow(() -> BookingRules.check(at(10, 15), at(11, 0), now, 15, 4, true));
        assertThrows(ReservationRequestException.class,
                () -> BookingRules.check(at(10, 30), at(11, 0), now, 60, 4, true));
    }

    private void check(LocalDateTime start, LocalDateTime end) {
        BookingRules.check(start, end, now, 30, 4, true);
    }

    private void assertRejected(LocalDateTime start, LocalDateTime end) {
        assertThrows(ReservationRequestException.class, () -> check(start, end));
    }

    private LocalDateTime at(int hour, int minute) {
        return LocalDateTime.of(2027, 1, 4, hour, minute);
    }
}
