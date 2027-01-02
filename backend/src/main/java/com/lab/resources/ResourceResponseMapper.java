package com.lab.resources;

final class ResourceResponseMapper {
    private ResourceResponseMapper() {
    }

    static ResourceSummaryResponse toSummary(Resource resource, ResourceStatus status, String departmentName) {
        return new ResourceSummaryResponse(
                resource.getId(),
                resource.getType(),
                resource.getName(),
                resource.getDescription(),
                resource.getDepartmentId(),
                departmentName,
                resource.getLocation(),
                resource.getCapacity(),
                status,
                resource.getOpenTime(),
                resource.getCloseTime(),
                imageUrl(resource),
                resource.getCategoryName());
    }

    static ResourceDetailResponse toDetail(Resource resource, ResourceStatus status, String departmentName) {
        ResourceDetailResponse.TypeDetails typeDetails;
        if (resource instanceof Laboratory laboratory) {
            typeDetails = new ResourceDetailResponse.LaboratoryDetails(
                    laboratory.getLabNumber(),
                    laboratory.getLabSupervisor(),
                    laboratory.getAvailableWorkstations(),
                    laboratory.getSupportedActivities());
        } else if (resource instanceof ComputerWorkstation workstation) {
            typeDetails = new ResourceDetailResponse.ComputerWorkstationDetails(
                    workstation.getComputerSpecifications(),
                    workstation.getInstalledSoftware(),
                    workstation.getOperatingSystem());
        } else if (resource instanceof ScientificEquipment equipment) {
            typeDetails = new ResourceDetailResponse.ScientificEquipmentDetails(
                    equipment.getEquipmentModel(),
                    equipment.getEquipmentSerialNumber(),
                    equipment.getUsageInstructions(),
                    equipment.getRequiredTraining());
        } else if (resource instanceof MeetingRoom room) {
            typeDetails = new ResourceDetailResponse.MeetingRoomDetails(
                    room.getRoomNumber(),
                    room.getSeatingCapacity(),
                    room.getAvailableFacilities());
        } else {
            throw new IllegalStateException("Unsupported resource subtype: " + resource.getClass().getName());
        }
        return new ResourceDetailResponse(
                resource.getId(),
                resource.getType(),
                resource.getName(),
                resource.getDescription(),
                resource.getDepartmentId(),
                departmentName,
                resource.getLocation(),
                resource.getCapacity(),
                status,
                resource.getOpenTime(),
                resource.getCloseTime(),
                imageUrl(resource),
                resource.getCategory() == null ? null : resource.getCategory().getId(),
                resource.getCategoryName(),
                typeDetails);
    }

    private static String imageUrl(Resource resource) {
        return resource.getImagePath() == null ? null : "/resources/" + resource.getId() + "/image";
    }
}
