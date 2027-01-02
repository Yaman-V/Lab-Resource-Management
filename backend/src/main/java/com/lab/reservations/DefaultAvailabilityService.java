package com.lab.reservations;

import com.lab.resources.MaintenanceWindowRepository;
import com.lab.resources.Resource;
import com.lab.resources.ResourceRepository;
import com.lab.resources.ResourceStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultAvailabilityService implements AvailabilityService {
    private static final LocalTime LAST_MINUTE = LocalTime.of(23, 59);

    private final ResourceRepository resources;
    private final MaintenanceWindowRepository maintenanceWindows;
    private final ReservationRepository reservations;

    public DefaultAvailabilityService(ResourceRepository resources,
                                      MaintenanceWindowRepository maintenanceWindows,
                                      ReservationRepository reservations) {
        this.resources = resources;
        this.maintenanceWindows = maintenanceWindows;
        this.reservations = reservations;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAvailable(Long resourceId, LocalDateTime start, LocalDateTime end) {
        if (resourceId == null || start == null || end == null || !end.isAfter(start)) {
            return false;
        }
        Resource resource = resources.findByIdAndDeletedFalse(resourceId).orElse(null);
        if (resource == null || resource.getStatus() != ResourceStatus.AVAILABLE) {
            return false;
        }
        if (!insideOperatingHours(resource, start, end)) {
            return false;
        }
        if (!maintenanceWindows.findOverlapping(resourceId, start, end).isEmpty()) {
            return false;
        }
        // Overlap: existing.start < end AND existing.end > start. Back-to-back slots do not overlap.
        return !reservations.existsByResourceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                resourceId, ReservationStatus.APPROVED, end, start);
    }

    private boolean insideOperatingHours(Resource resource, LocalDateTime start, LocalDateTime end) {
        LocalTime open = resource.getOpenTime();
        LocalTime close = resource.getCloseTime();
        // 24:00 cannot be stored, so closing at 23:59 means open until midnight.
        boolean untilMidnight = !close.isBefore(LAST_MINUTE);
        LocalDate day = start.toLocalDate();
        LocalDateTime closes = untilMidnight ? day.plusDays(1).atStartOfDay() : day.atTime(close);
        if (!end.isAfter(closes)) {
            return !start.toLocalTime().isBefore(open);
        }
        // Past the first day: only a resource that never closes is open the whole time.
        return untilMidnight && open.equals(LocalTime.MIDNIGHT);
    }
}
