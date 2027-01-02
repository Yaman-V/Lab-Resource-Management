package com.lab.resources;

import java.time.LocalTime;

public record ResourceDetailResponse(
        Long id,
        ResourceType type,
        String name,
        String description,
        Long departmentId,
        String departmentName,
        String location,
        Integer capacity,
        ResourceStatus status,
        LocalTime openTime,
        LocalTime closeTime,
        String imageUrl,
        Long categoryId,
        String categoryName,
        TypeDetails typeDetails) {

    public sealed interface TypeDetails permits
            LaboratoryDetails, ComputerWorkstationDetails, ScientificEquipmentDetails, MeetingRoomDetails {
    }

    public record LaboratoryDetails(
            String labNumber,
            String labSupervisor,
            Integer availableWorkstations,
            String supportedActivities) implements TypeDetails {
    }

    public record ComputerWorkstationDetails(
            String computerSpecifications,
            String installedSoftware,
            String operatingSystem) implements TypeDetails {
    }

    public record ScientificEquipmentDetails(
            String equipmentModel,
            String equipmentSerialNumber,
            String usageInstructions,
            String requiredTraining) implements TypeDetails {
    }

    public record MeetingRoomDetails(
            String roomNumber,
            Integer seatingCapacity,
            String availableFacilities) implements TypeDetails {
    }
}
