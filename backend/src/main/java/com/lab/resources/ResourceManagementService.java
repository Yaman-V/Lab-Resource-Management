package com.lab.resources;

import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.identity.DepartmentRepository;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceManagementService {
    private final ResourceRepository resourceRepository;
    private final UserRepository userRepository;
    private final MaintenanceWindowRepository maintenanceWindowRepository;
    private final DepartmentRepository departmentRepository;
    private final ResourceCategoryRepository categoryRepository;

    private final ResourceReservationReadRepository reservationReadRepository;

    public ResourceManagementService(
            ResourceReservationReadRepository reservationReadRepository,
            ResourceRepository resourceRepository,
            UserRepository userRepository,
            MaintenanceWindowRepository maintenanceWindowRepository,
            DepartmentRepository departmentRepository,
            ResourceCategoryRepository categoryRepository) {
        this.reservationReadRepository = reservationReadRepository;
        this.resourceRepository = resourceRepository;
        this.userRepository = userRepository;
        this.maintenanceWindowRepository = maintenanceWindowRepository;
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<ResourceSummaryResponse> listResources(Authentication authentication) {
        ManagerContext actor = loadActor(authentication);
        List<Resource> resources = actor.systemAdmin()
                ? resourceRepository.findByDeletedFalse()
                : resourceRepository.findByDepartmentIdAndDeletedFalse(actor.user().getDepartmentId());
        Set<Long> activeResourceIds = activeResourceIds(resources);
        return resources.stream()
                .map(resource -> ResourceResponseMapper.toSummary(
                        resource, effectiveStatus(resource, activeResourceIds), departmentName(resource.getDepartmentId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResourceDetailResponse getResource(Authentication authentication, Long id) {
        ManagerContext actor = loadActor(authentication);
        Resource resource = findManagedResource(actor, id);
        return toDetail(resource);
    }

    @Transactional(readOnly = true)
    public String getImagePath(Authentication authentication, Long id) {
        ManagerContext actor = loadActor(authentication);
        return findManagedResource(actor, id).getImagePath();
    }

    @Transactional
    public ResourceDetailResponse createResource(Authentication authentication, ResourceWriteRequest request) {
        return createResource(authentication, request, null);
    }

    @Transactional
    public ResourceDetailResponse createResource(
            Authentication authentication, ResourceWriteRequest request, String imagePath) {
        ManagerContext actor = loadActor(authentication);
        Long departmentId = resolveDepartment(actor, request.departmentId());

        Resource resource = ResourceFactory.forType(request.type()).createResource();
        resource.setDepartmentId(departmentId);
        resource.setImagePath(imagePath);

        applyRequest(resource, request);
        return toDetail(resourceRepository.save(resource));
    }

    @Transactional
    public ResourceDetailResponse updateResource(
            Authentication authentication, Long id, ResourceWriteRequest request) {
        return updateResource(authentication, id, request, null, false);
    }

    @Transactional
    public ResourceDetailResponse updateResource(
            Authentication authentication, Long id, ResourceWriteRequest request, String imagePath, boolean removeImage) {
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
        if (removeImage) {
            resource.setImagePath(null);
        } else if (imagePath != null) {
            resource.setImagePath(imagePath);
        }
        return toDetail(resourceRepository.save(resource));
    }

    @Transactional
    public void deleteResource(Authentication authentication, Long id) {
        ManagerContext actor = loadActor(authentication);
        // Lock before checking, so a booking or approval cannot slip in between the check and the delete.
        Resource resource = requireManaged(actor, id, resourceRepository.findByIdForUpdate(id));
        if (resourceRepository.hasActiveReservations(id, LocalDateTime.now())) {
            throw new ResourceConflictException(
                    "Cancel or reject this resource's active reservations before deleting it");
        }
        resource.setDeleted(true);
        resource.setCategory(null); // otherwise a resource nobody can see would block deleting its category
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
        return toDetail(resourceRepository.save(resource));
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
        return toDetail(resourceRepository.save(resource));
    }

    private void ensureNotUnderMaintenance(Resource resource) {
        LocalDateTime now = LocalDateTime.now();
        if (resource.getStatus() == ResourceStatus.UNDER_MAINTENANCE
                || maintenanceWindowRepository
                        .existsByResourceIdAndStartTimeLessThanEqualAndEndTimeGreaterThan(
                                resource.getId(), now, now)) {
            throw new ResourceConflictException("Resource status is managed by its maintenance windows");
        }
    }

    @Transactional(readOnly = true)
    public List<MaintenanceWindowResponse> listMaintenanceWindows(Authentication authentication, Long resourceId) {
        ManagerContext actor = loadActor(authentication);
        findManagedResource(actor, resourceId);
        return maintenanceWindowRepository.findByResourceIdOrderByStartTimeAsc(resourceId).stream()
                .map(MaintenanceWindowResponse::from)
                .toList();
    }

    @Transactional
    public MaintenanceWindowResponse createMaintenanceWindow(
            Authentication authentication, Long resourceId, MaintenanceWindowWriteRequest request) {
        ManagerContext actor = loadActor(authentication);
        // Lock before checking, so an approval cannot slip in between the check and the save.
        requireManaged(actor, resourceId, resourceRepository.findByIdForUpdate(resourceId));
        if (request.startTime() == null || request.endTime() == null
                || !request.endTime().isAfter(request.startTime())) {
            throw new ResourceRequestException("endTime must be after startTime");
        }
        // The form has no seconds, so the current minute still counts as now.
        if (request.startTime().isBefore(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES))) {
            throw new ResourceRequestException("Maintenance cannot start in the past");
        }
        if (resourceRepository.hasApprovedReservationOverlap(resourceId, request.startTime(), request.endTime())) {
            throw new ResourceConflictException("Maintenance window overlaps an approved reservation");
        }

        MaintenanceWindow window = new MaintenanceWindow();
        window.setResourceId(resourceId);
        window.setStartTime(request.startTime());
        window.setEndTime(request.endTime());
        window.setReason(request.reason());
        window.setCreatedBy(actor.user().getId());
        return MaintenanceWindowResponse.from(maintenanceWindowRepository.save(window));
    }

    @Transactional
    public void deleteMaintenanceWindow(Authentication authentication, Long resourceId, Long windowId) {
        ManagerContext actor = loadActor(authentication);
        findManagedResource(actor, resourceId);
        MaintenanceWindow window = maintenanceWindowRepository.findByIdAndResourceId(windowId, resourceId)
                .orElseThrow(() -> new ResourceNotFoundException(windowId));
        maintenanceWindowRepository.delete(window);
    }

    @Transactional(readOnly = true)
    public List<ResourceReservationHistoryResponse> reservationHistory(
            Authentication authentication, Long resourceId) {
        findManagedResource(loadActor(authentication), resourceId);
        return reservationReadRepository.findHistoryByResourceId(resourceId);
    }

    @Transactional(readOnly = true)
    public ResourceUtilizationResponse utilization(
            Authentication authentication, Long resourceId, LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new ResourceRequestException("The end date must not be before the start date");
        }
        if (to.isAfter(from.plusDays(366))) {
            throw new ResourceRequestException("Choose a range of at most 366 days");
        }
        Resource resource = findManagedResource(loadActor(authentication), resourceId);
        return ResourceUtilizationCalculator.calculate(
                resourceId, from, to, resource.getOpenTime(), resource.getCloseTime(),
                reservationReadRepository.findOverlappingByResourceId(resourceId, from, to),
                maintenanceWindowRepository.findOverlapping(resourceId, from, to));
    }

    private ResourceDetailResponse toDetail(Resource resource) {
        return ResourceResponseMapper.toDetail(resource, effectiveStatus(resource), departmentName(resource.getDepartmentId()));
    }

    @Transactional(readOnly = true)
    public String departmentName(Authentication authentication) {
        ManagerContext actor = loadActor(authentication);
        return departmentName(actor.user().getDepartmentId());
    }

    private String departmentName(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId).map(com.lab.identity.Department::getName).orElse(null);
    }

    private ResourceStatus effectiveStatus(Resource resource) {
        LocalDateTime now = LocalDateTime.now();
        return maintenanceWindowRepository.existsByResourceIdAndStartTimeLessThanEqualAndEndTimeGreaterThan(
                        resource.getId(), now, now)
                ? ResourceStatus.UNDER_MAINTENANCE
                : resource.getStatus();
    }

    private ResourceStatus effectiveStatus(Resource resource, Set<Long> activeResourceIds) {
        return activeResourceIds.contains(resource.getId())
                ? ResourceStatus.UNDER_MAINTENANCE
                : resource.getStatus();
    }

    private Set<Long> activeResourceIds(List<Resource> resources) {
        List<Long> resourceIds = resources.stream().map(Resource::getId).toList();
        if (resourceIds.isEmpty()) {
            return Set.of();
        }
        return maintenanceWindowRepository.findActiveResourceIds(resourceIds, LocalDateTime.now()).stream()
                .collect(Collectors.toSet());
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
        return requireManaged(actor, id, resourceRepository.findByIdAndDeletedFalse(id));
    }

    private Resource requireManaged(ManagerContext actor, Long id, Optional<Resource> found) {
        Resource resource = found.orElseThrow(() -> new ResourceNotFoundException(id));
        if (!actor.systemAdmin() && !actor.user().getDepartmentId().equals(resource.getDepartmentId())) {
            throw new ResourceNotFoundException(id);
        }
        return resource;
    }

    private ResourceCategory findCategory(Long id) {
        if (id == null) {
            return null;
        }
        return categoryRepository.findByIdForShare(id)
                .orElseThrow(() -> new ResourceRequestException("Category not found"));
    }

    private void applyRequest(Resource resource, ResourceWriteRequest request) {
        resource.setName(request.name());
        resource.setDescription(request.description());
        resource.setCategory(findCategory(request.categoryId()));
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
