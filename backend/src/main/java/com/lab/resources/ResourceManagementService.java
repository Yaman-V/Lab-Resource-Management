package com.lab.resources;

import com.lab.identity.User;
import com.lab.identity.UserRepository;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceManagementService {
    private final ResourceRepository resourceRepository;
    private final UserRepository userRepository;

    public ResourceManagementService(ResourceRepository resourceRepository, UserRepository userRepository) {
        this.resourceRepository = resourceRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ResourceSummaryResponse> listResources(Authentication authentication) {
        ManagerContext actor = loadActor(authentication);
        List<Resource> resources = actor.systemAdmin()
                ? resourceRepository.findByDeletedFalse()
                : resourceRepository.findByDepartmentIdAndDeletedFalse(actor.user().getDepartmentId());
        return resources.stream().map(ResourceResponseMapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ResourceDetailResponse getResource(Authentication authentication, Long id) {
        ManagerContext actor = loadActor(authentication);
        return ResourceResponseMapper.toDetail(findManagedResource(actor, id));
    }

    @Transactional
    public ResourceDetailResponse createResource(Authentication authentication, ResourceWriteRequest request) {
        ManagerContext actor = loadActor(authentication);
        Long departmentId = resolveDepartment(actor, request.departmentId());

        Resource resource = ResourceFactory.forType(request.type()).createResource();
        resource.setDepartmentId(departmentId);

        applyRequest(resource, request);
        return ResourceResponseMapper.toDetail(resourceRepository.save(resource));
    }

    @Transactional
    public ResourceDetailResponse updateResource(
            Authentication authentication, Long id, ResourceWriteRequest request) {
        ManagerContext actor = loadActor(authentication);
        Resource resource = findManagedResource(actor, id);
        // we did not allow changing the type of resource or department after creation, because it will add complexity to the system.
        if (resource.getType() != request.type()) {
            throw new ResourceRequestException("Resource type cannot be changed after creation");
        }
        if (request.departmentId() != null && !request.departmentId().equals(resource.getDepartmentId())) {
            throw new ResourceRequestException("Resource department cannot be changed");
        }
        applyRequest(resource, request);
        return ResourceResponseMapper.toDetail(resourceRepository.save(resource));
    }

    @Transactional
    public void deleteResource(Authentication authentication, Long id) {
        ManagerContext actor = loadActor(authentication);
        Resource resource = findManagedResource(actor, id);
        resource.setDeleted(true);
        resourceRepository.save(resource);
    }

    @Transactional
    public ResourceDetailResponse activate(Authentication authentication, Long id) {
        return changeStatus(authentication, id, ResourceStatus.INACTIVE, ResourceStatus.AVAILABLE);
    }

    @Transactional
    public ResourceDetailResponse deactivate(Authentication authentication, Long id) {
        ManagerContext actor = loadActor(authentication);
        Resource resource = findManagedResource(actor, id);
        ensureNotUnderMaintenance(resource);
        resource.setStatus(ResourceStatus.INACTIVE);
        return ResourceResponseMapper.toDetail(resourceRepository.save(resource));
    }

    @Transactional
    public ResourceDetailResponse markUnavailable(Authentication authentication, Long id) {
        return changeStatus(authentication, id, ResourceStatus.AVAILABLE, ResourceStatus.UNAVAILABLE);
    }

    @Transactional
    public ResourceDetailResponse markAvailable(Authentication authentication, Long id) {
        return changeStatus(authentication, id, ResourceStatus.UNAVAILABLE, ResourceStatus.AVAILABLE);
    }

    private ResourceDetailResponse changeStatus(
            Authentication authentication, Long id, ResourceStatus expected, ResourceStatus next) {
        ManagerContext actor = loadActor(authentication);
        Resource resource = findManagedResource(actor, id);
        ensureNotUnderMaintenance(resource);
        if (resource.getStatus() != expected && resource.getStatus() != next) {
            throw new ResourceConflictException("Resource status cannot be changed from " + resource.getStatus());
        }
        resource.setStatus(next);
        return ResourceResponseMapper.toDetail(resourceRepository.save(resource));
    }


    private void ensureNotUnderMaintenance(Resource resource) {
        if (resource.getStatus() == ResourceStatus.UNDER_MAINTENANCE) {
            throw new ResourceConflictException("Resource status is managed by its maintenance windows");
        }
    }

    private ManagerContext loadActor(Authentication authentication) {
        User actor = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        boolean systemAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_SYSTEM_ADMIN"::equals);
        return new ManagerContext(actor, systemAdmin);
    }

    private Long resolveDepartment(ManagerContext actor, Long requestedDepartmentId) {
        if (!actor.systemAdmin()) {
            if (requestedDepartmentId != null
                    && !requestedDepartmentId.equals(actor.user().getDepartmentId())) {
                throw new AccessDeniedException("Lab admins may only manage their own department");
            }
            return actor.user().getDepartmentId();
        }

        if (requestedDepartmentId == null) {
            throw new ResourceRequestException("departmentId is required for system administrators");
        }

        return requestedDepartmentId;
    }

    private Resource findManagedResource(ManagerContext actor, Long id) {
        Resource resource = resourceRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        if (!actor.systemAdmin() && !actor.user().getDepartmentId().equals(resource.getDepartmentId())) {
            throw new ResourceNotFoundException(id);
        }
        return resource;
    }

    private void applyRequest(Resource resource, ResourceWriteRequest request) {
        resource.setName(request.name());
        resource.setDescription(request.description());
        resource.setLocation(request.location());
        resource.setCapacity(request.capacity());
        resource.setOpenTime(request.openTime());
        resource.setCloseTime(request.closeTime());

        if (resource instanceof Laboratory laboratory) {
            laboratory.setLabNumber(request.labNumber());
            laboratory.setLabSupervisor(request.labSupervisor());
            laboratory.setAvailableWorkstations(request.availableWorkstations());
            laboratory.setSupportedActivities(request.supportedActivities());
        }
        else if (resource instanceof ComputerWorkstation workstation) {
            workstation.setComputerSpecifications(request.computerSpecifications());
            workstation.setInstalledSoftware(request.installedSoftware());
            workstation.setOperatingSystem(request.operatingSystem());
        }
        else if (resource instanceof ScientificEquipment equipment) {
            equipment.setEquipmentModel(request.equipmentModel());
            equipment.setEquipmentSerialNumber(request.equipmentSerialNumber());
            equipment.setUsageInstructions(request.usageInstructions());
            equipment.setRequiredTraining(request.requiredTraining());
        }
        else if (resource instanceof MeetingRoom room) {
            room.setRoomNumber(request.roomNumber());
            room.setSeatingCapacity(request.seatingCapacity());
            room.setAvailableFacilities(request.availableFacilities());
        }
        else {
            throw new IllegalStateException("Unsupported resource subtype: " + resource.getClass().getName());
        }
    }

    private record ManagerContext(User user, boolean systemAdmin) {}
}
