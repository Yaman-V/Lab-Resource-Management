package com.lab.resources;

import java.time.LocalDateTime;

public record MaintenanceWindowResponse(
        Long id,
        Long resourceId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String reason) {
// THis is small helper, a mapper between the entity and the response object.
    static MaintenanceWindowResponse from(MaintenanceWindow window) {
        return new MaintenanceWindowResponse(
                window.getId(),
                window.getResourceId(),
                window.getStartTime(),
                window.getEndTime(),
                window.getReason());
    }
}
