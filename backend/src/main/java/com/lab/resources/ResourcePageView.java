package com.lab.resources;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class ResourcePageView {
    private ResourcePageView() {}

    static Map<String, Object> summary(ResourceSummaryResponse resource) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", resource.id());
        view.put("type", resource.type());
        view.put("typeLabel", label(resource.type().name()));
        view.put("name", resource.name());
        view.put("description", resource.description());
        view.put("departmentId", resource.departmentId());
        view.put("departmentName", resource.departmentName() == null ? "Unknown department" : resource.departmentName());
        view.put("categoryName", resource.categoryName());
        view.put("location", resource.location());
        view.put("capacity", resource.capacity());
        view.put("status", resource.status());
        view.put("statusKey", resource.status().name());
        view.put("statusLabel", label(resource.status().name()));
        view.put("openTime", time(resource.openTime()));
        view.put("closeTime", time(resource.closeTime()));
        view.put("imageUrl", resource.imageUrl());
        return view;
    }

    static Map<String, Object> detail(ResourceDetailResponse resource) {
        Map<String, Object> view = new LinkedHashMap<>(summary(new ResourceSummaryResponse(
                resource.id(),
                resource.type(),
                resource.name(),
                resource.description(),
                resource.departmentId(),
                resource.departmentName(),
                resource.location(),
                resource.capacity(),
                resource.status(),
                resource.openTime(),
                resource.closeTime(),
                resource.imageUrl(),
                resource.categoryName())));
        Map<String, Object> typeDetails = new LinkedHashMap<>();
        if (resource.typeDetails() instanceof ResourceDetailResponse.LaboratoryDetails details) {
            typeDetails.put("Lab number", details.labNumber());
            typeDetails.put("Lab supervisor", details.labSupervisor());
            typeDetails.put("Available workstations", details.availableWorkstations());
            typeDetails.put("Supported activities", details.supportedActivities());
        } else if (resource.typeDetails() instanceof ResourceDetailResponse.ComputerWorkstationDetails details) {
            typeDetails.put("Computer specifications", details.computerSpecifications());
            typeDetails.put("Installed software", details.installedSoftware());
            typeDetails.put("Operating system", details.operatingSystem());
        } else if (resource.typeDetails() instanceof ResourceDetailResponse.ScientificEquipmentDetails details) {
            typeDetails.put("Equipment model", details.equipmentModel());
            typeDetails.put("Serial number", details.equipmentSerialNumber());
            typeDetails.put("Usage instructions", details.usageInstructions());
            typeDetails.put("Required training", details.requiredTraining());
        } else if (resource.typeDetails() instanceof ResourceDetailResponse.MeetingRoomDetails details) {
            typeDetails.put("Room number", details.roomNumber());
            typeDetails.put("Seating capacity", details.seatingCapacity());
            typeDetails.put("Available facilities", details.availableFacilities());
        }
        view.put("typeDetails", typeDetails);
        return view;
    }

    static Map<String, Object> maintenance(MaintenanceWindowResponse window) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", window.id());
        view.put("resourceId", window.resourceId());
        view.put("startTime", window.startTime().toString().replace('T', ' '));
        view.put("endTime", window.endTime().toString().replace('T', ' '));
        view.put("reason", window.reason());
        return view;
    }

    static Map<String, Object> history(ResourceReservationHistoryResponse item) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("userName", item.userName());
        view.put("startTime", dateTime(item.startTime()));
        view.put("endTime", dateTime(item.endTime()));
        view.put("purpose", item.purpose());
        view.put("statusLabel", label(item.status()));
        view.put("rejectionReason", item.rejectionReason());
        view.put("decidedAt", dateTime(item.decidedAt()));
        return view;
    }

    static Map<String, Object> utilization(ResourceUtilizationResponse report) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("percent", report.utilizationPercent().toPlainString());
        view.put("bookedHours", hours(report.bookedMinutes()));
        view.put("schedulableHours", hours(report.schedulableMinutes()));
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String status : new String[] {"PENDING_APPROVAL", "APPROVED", "COMPLETED", "REJECTED", "CANCELLED"}) {
            counts.put(label(status), report.statusCounts().getOrDefault(status, 0L));
        }
        view.put("counts", counts);
        return view;
    }

    private static String hours(long minutes) {
        return String.format(Locale.ROOT, "%.1f", minutes / 60.0);
    }

    private static String dateTime(java.time.LocalDateTime value) {
        return value == null ? "" : value.toString().substring(0, 16).replace('T', ' ');
    }

    private static String time(java.time.LocalTime value) {
        return value == null ? "" : value.toString().substring(0, 5);
    }

    static String label(String value) {
        String label = value.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(label.charAt(0)) + label.substring(1);
    }
}
