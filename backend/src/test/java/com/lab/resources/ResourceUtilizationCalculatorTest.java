package com.lab.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResourceUtilizationCalculatorTest {
    @Test
    void countsApprovedAndCompletedTimeAndSubtractsMaintenance() {
        LocalDateTime from = LocalDateTime.of(2026, 12, 21, 8, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 21, 18, 0);
        List<ReservationTimeRange> reservations = List.of(
                interval(from.minusHours(1), from.plusHours(1), "APPROVED"),
                interval(from.plusHours(1), from.plusHours(3), "COMPLETED"),
                interval(from.plusHours(3), from.plusHours(5), "PENDING_APPROVAL"),
                interval(from.plusHours(5), from.plusHours(6), "REJECTED"),
                interval(from.plusHours(6), from.plusHours(7), "CANCELLED"));
        MaintenanceWindow maintenance = maintenance(from.plusHours(3), from.plusHours(4));

        ResourceUtilizationResponse result = ResourceUtilizationCalculator.calculate(
                8L, from, to, LocalTime.of(8, 0), LocalTime.of(18, 0), reservations, List.of(maintenance));

        assertEquals(180, result.bookedMinutes());
        assertEquals(540, result.schedulableMinutes());
        assertEquals(new BigDecimal("33.33"), result.utilizationPercent());
    }

    @Test
    void unionsOverlappingBookingsAndMaintenanceWithoutDoubleCounting() {
        LocalDateTime from = LocalDateTime.of(2026, 12, 21, 8, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 21, 18, 0);
        List<ReservationTimeRange> reservations = List.of(
                interval(from.plusHours(1), from.plusHours(3), "APPROVED"),
                interval(from.plusHours(2), from.plusHours(4), "COMPLETED"));
        List<MaintenanceWindow> maintenance = List.of(
                maintenance(from.plusHours(5), from.plusHours(7)),
                maintenance(from.plusHours(6), from.plusHours(8)));

        ResourceUtilizationResponse result = ResourceUtilizationCalculator.calculate(
                8L, from, to, LocalTime.of(8, 0), LocalTime.of(18, 0), reservations, maintenance);

        assertEquals(180, result.bookedMinutes());
        assertEquals(420, result.schedulableMinutes());
        assertEquals(new BigDecimal("42.86"), result.utilizationPercent());
    }

    @Test
    void clipsOperatingHoursToRequestedRangeAndReturnsZeroWhenNothingIsSchedulable() {
        LocalDateTime from = LocalDateTime.of(2026, 12, 21, 6, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 21, 9, 0);
        MaintenanceWindow maintenance = maintenance(from.plusHours(2), to);

        ResourceUtilizationResponse result = ResourceUtilizationCalculator.calculate(
                8L, from, to, LocalTime.of(8, 0), LocalTime.of(18, 0), List.of(), List.of(maintenance));

        assertEquals(0, result.bookedMinutes());
        assertEquals(0, result.schedulableMinutes());
        assertEquals(new BigDecimal("0.00"), result.utilizationPercent());
    }

    private ReservationTimeRange interval(LocalDateTime start, LocalDateTime end, String status) {
        return new ReservationTimeRange(start, end, status);
    }

    private MaintenanceWindow maintenance(LocalDateTime start, LocalDateTime end) {
        MaintenanceWindow window = new MaintenanceWindow();
        window.setStartTime(start);
        window.setEndTime(end);
        return window;
    }
}
