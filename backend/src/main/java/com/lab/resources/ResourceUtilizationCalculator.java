package com.lab.resources;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Booked time divided by schedulable time (operating hours minus maintenance). */
final class ResourceUtilizationCalculator {
    private static final List<String> BOOKED = List.of("APPROVED", "COMPLETED");

    private ResourceUtilizationCalculator() {}

    private record Interval(LocalDateTime start, LocalDateTime end) {}

    static ResourceUtilizationResponse calculate(
            Long resourceId, LocalDateTime from, LocalDateTime to, LocalTime open, LocalTime close,
            List<ReservationTimeRange> reservations, List<MaintenanceWindow> maintenance) {
        long booked = 0;
        long schedulable = 0;
        for (LocalDate day = from.toLocalDate(); day.atStartOfDay().isBefore(to); day = day.plusDays(1)) {
            LocalDateTime start = later(day.atTime(open), from);
            LocalDateTime end = earlier(day.atTime(close), to);
            if (!start.isBefore(end)) {
                continue;
            }
            Interval hours = new Interval(start, end);

            List<Interval> blocked = new ArrayList<>();
            for (MaintenanceWindow window : maintenance) {
                addClipped(blocked, hours, window.getStartTime(), window.getEndTime());
            }
            long blockedMinutes = unionMinutes(blocked);

            // Booked outside maintenance = (bookings OR maintenance) - maintenance.
            for (ReservationTimeRange reservation : reservations) {
                if (BOOKED.contains(reservation.status())) {
                    addClipped(blocked, hours, reservation.startTime(), reservation.endTime());
                }
            }
            booked += unionMinutes(blocked) - blockedMinutes;
            schedulable += Duration.between(start, end).toMinutes() - blockedMinutes;
        }

        BigDecimal percent = schedulable == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(booked * 100)
                        .divide(BigDecimal.valueOf(schedulable), 2, RoundingMode.HALF_UP);
        Map<String, Long> counts = reservations.stream()
                .collect(Collectors.groupingBy(ReservationTimeRange::status, Collectors.counting()));
        return new ResourceUtilizationResponse(resourceId, booked, schedulable, percent, counts);
    }

    private static void addClipped(
            List<Interval> target, Interval hours, LocalDateTime start, LocalDateTime end) {
        LocalDateTime clippedStart = later(start, hours.start());
        LocalDateTime clippedEnd = earlier(end, hours.end());
        if (clippedStart.isBefore(clippedEnd)) {
            target.add(new Interval(clippedStart, clippedEnd));
        }
    }

    private static long unionMinutes(List<Interval> intervals) {
        long minutes = 0;
        LocalDateTime covered = null;
        for (Interval interval : intervals.stream().sorted(Comparator.comparing(Interval::start)).toList()) {
            LocalDateTime start = covered == null ? interval.start() : later(interval.start(), covered);
            if (start.isBefore(interval.end())) {
                minutes += Duration.between(start, interval.end()).toMinutes();
                covered = interval.end();
            }
        }
        return minutes;
    }

    private static LocalDateTime later(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDateTime earlier(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }
}
