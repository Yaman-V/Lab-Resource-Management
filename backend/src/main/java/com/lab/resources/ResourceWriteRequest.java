package com.lab.resources;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;

public record ResourceWriteRequest(
        @NotNull ResourceType type,
        @NotBlank @Size(max = 150) String name,
        String description,
        @Positive Long departmentId,
        @Size(max = 200) String location,
        @Positive Integer capacity,
        @NotNull LocalTime openTime,
        @NotNull LocalTime closeTime,
        @Size(max = 30) String labNumber,
        @Size(max = 150) String labSupervisor,
        @Positive Integer availableWorkstations,
        String supportedActivities,
        String computerSpecifications,
        String installedSoftware,
        @Size(max = 100) String operatingSystem,
        @Size(max = 100) String equipmentModel,
        @Size(max = 100) String equipmentSerialNumber,
        String usageInstructions,
        String requiredTraining,
        @Size(max = 30) String roomNumber,
        @Positive Integer seatingCapacity,
        String availableFacilities,
        Long categoryId) {

    @AssertTrue(message = "openTime must be before closeTime")
    public boolean isOperatingHoursValid() {
        return openTime != null && closeTime != null && openTime.isBefore(closeTime);
    }
}
