package com.lab.reservations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.lab.resources.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DefaultAvailabilityServiceTest {
    private final ResourceRepository resources = mock(ResourceRepository.class);
    private final MaintenanceWindowRepository maintenance = mock(MaintenanceWindowRepository.class);
    private final ReservationRepository reservations = mock(ReservationRepository.class);
    private final Resource resource = mock(Resource.class);
    private final AvailabilityService service =
            new DefaultAvailabilityService(resources, maintenance, reservations);

    @BeforeEach
    void openResource() {
        when(resource.getStatus()).thenReturn(ResourceStatus.AVAILABLE);
        when(resource.getOpenTime()).thenReturn(LocalTime.of(8, 0));
        when(resource.getCloseTime()).thenReturn(LocalTime.of(18, 0));
        when(resources.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(resource));
    }

    @Test
    void availableWhenNothingBlocks() {
        assertTrue(service.isAvailable(1L, at(8), at(18)));
    }

    @Test
    void rejectsEndBeforeStart() {
        assertFalse(service.isAvailable(1L, at(11), at(10)));
    }

    @Test
    void rejectsMissingResource() {
        assertFalse(service.isAvailable(2L, at(10), at(11)));
    }

    @Test
    void rejectsInactiveResource() {
        when(resource.getStatus()).thenReturn(ResourceStatus.INACTIVE);
        assertFalse(service.isAvailable(1L, at(10), at(11)));
    }

    @Test
    void rejectsOutsideOperatingHours() {
        assertFalse(service.isAvailable(1L, at(7), at(9)));
        assertFalse(service.isAvailable(1L, at(17), at(19)));
        assertFalse(service.isAvailable(1L, at(10), at(11).plusDays(1)));
    }

    @Test
    void acceptsOvernightOnlyWhenOpenAroundTheClock() {
        hours(LocalTime.MIDNIGHT, LocalTime.of(23, 59));
        assertTrue(service.isAvailable(1L, at(22), at(2).plusDays(1)));
        assertTrue(service.isAvailable(1L, at(22), at(0).plusDays(1)));

        hours(LocalTime.MIDNIGHT, LocalTime.of(23, 0));
        assertFalse(service.isAvailable(1L, at(22), at(2).plusDays(1)));
    }

    @Test
    void closingAt2359MeansOpenUntilMidnight() {
        hours(LocalTime.of(8, 0), LocalTime.of(23, 59));
        assertTrue(service.isAvailable(1L, at(22), at(0).plusDays(1)));
        assertFalse(service.isAvailable(1L, at(22), at(1).plusDays(1)));
        assertFalse(service.isAvailable(1L, at(7), at(9)));
    }

    @Test
    void rejectsMaintenanceOverlap() {
        when(maintenance.findOverlapping(1L, at(10), at(11)))
                .thenReturn(List.of(mock(MaintenanceWindow.class)));
        assertFalse(service.isAvailable(1L, at(10), at(11)));
    }

    @Test
    void rejectsApprovedReservationOverlap() {
        when(reservations.existsByResourceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                1L, ReservationStatus.APPROVED, at(11), at(10))).thenReturn(true);
        assertFalse(service.isAvailable(1L, at(10), at(11)));
    }

    private void hours(LocalTime open, LocalTime close) {
        when(resource.getOpenTime()).thenReturn(open);
        when(resource.getCloseTime()).thenReturn(close);
    }

    private LocalDateTime at(int hour) {
        return LocalDateTime.of(2027, 1, 4, hour, 0);
    }
}