package com.lab.resources;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceCatalogService {
    private final ResourceRepository resourceRepository;

    public ResourceCatalogService(ResourceRepository resourceRepository) {
        this.resourceRepository = resourceRepository;
    }

    @Transactional(readOnly = true)
    public List<ResourceSummaryResponse> listResources() {
        return resourceRepository.findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus.INACTIVE).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResourceDetailResponse getResource(Long id) {
        Resource resource = resourceRepository
                .findByIdAndDeletedFalseAndStatusNot(id, ResourceStatus.INACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        return toDetail(resource);
    }

    private ResourceSummaryResponse toSummary(Resource resource) {
        return new ResourceSummaryResponse(
                resource.getId(),
                resource.getType(),
                resource.getName(),
                resource.getDescription(),
                resource.getDepartmentId(),
                resource.getLocation(),
                resource.getCapacity(),
                resource.getStatus(),
                resource.getOpenTime(),
                resource.getCloseTime());
    }

    private ResourceDetailResponse toDetail(Resource resource) {
        ResourceDetailResponse.TypeDetails typeDetails;
        if (resource instanceof Laboratory laboratory) {
            typeDetails = new ResourceDetailResponse.LaboratoryDetails(
                    laboratory.getLabNumber(),
                    laboratory.getLabSupervisor(),
                    laboratory.getAvailableWorkstations(),
                    laboratory.getSupportedActivities());
        }
        else if (resource instanceof ComputerWorkstation workstation) {
            typeDetails = new ResourceDetailResponse.ComputerWorkstationDetails(
                    workstation.getComputerSpecifications(),
                    workstation.getInstalledSoftware(),
                    workstation.getOperatingSystem());
        }
        else if (resource instanceof ScientificEquipment equipment) {
            typeDetails = new ResourceDetailResponse.ScientificEquipmentDetails(
                    equipment.getEquipmentModel(),
                    equipment.getEquipmentSerialNumber(),
                    equipment.getUsageInstructions(),
                    equipment.getRequiredTraining());
        }
        else if (resource instanceof MeetingRoom room) {
            typeDetails = new ResourceDetailResponse.MeetingRoomDetails(
                    room.getRoomNumber(),
                    room.getSeatingCapacity(),
                    room.getAvailableFacilities());
        }
        else {
            throw new IllegalStateException("Unsupported resource subtype: " + resource.getClass().getName());
        }

        return new ResourceDetailResponse(
                resource.getId(),
                resource.getType(),
                resource.getName(),
                resource.getDescription(),
                resource.getDepartmentId(),
                resource.getLocation(),
                resource.getCapacity(),
                resource.getStatus(),
                resource.getOpenTime(),
                resource.getCloseTime(),
                typeDetails);
    }
}
