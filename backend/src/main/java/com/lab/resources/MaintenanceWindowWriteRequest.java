package com.lab.resources;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record MaintenanceWindowWriteRequest(
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        String reason) {
}
