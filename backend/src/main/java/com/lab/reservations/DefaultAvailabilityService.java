package com.lab.reservations;

import com.lab.resources.MaintenanceWindowRepository;
import com.lab.resources.Resource;
import com.lab.resources.ResourceRepository;
import com.lab.resources.ResourceStatus;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultAvailabilityService implements AvailabilityService {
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
        return start.toLocalDate().equals(end.toLocalDate())
                && !start.toLocalTime().isBefore(resource.getOpenTime())
                && !end.toLocalTime().isAfter(resource.getCloseTime());
    }
}
