package com.lab.resources;

import com.lab.identity.User;
import com.lab.identity.UserRepository;
import com.lab.identity.DepartmentRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceCatalogService {
    private final ResourceRepository resourceRepository;
    private final MaintenanceWindowRepository maintenanceWindowRepository;
    private final DepartmentRepository departmentRepository;

    private final UserRepository userRepository;

    public ResourceCatalogService(
            ResourceRepository resourceRepository, MaintenanceWindowRepository maintenanceWindowRepository,
            UserRepository userRepository, DepartmentRepository departmentRepository) {
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.maintenanceWindowRepository = maintenanceWindowRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public List<ResourceSummaryResponse> listResources(Authentication authentication) {
        Long departmentId = studentDepartment(authentication);
        List<Resource> resources =
                resourceRepository.findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus.INACTIVE)
                        .stream()
                        .filter(resource -> isVisible(resource, departmentId))
                        .toList();
        Set<Long> activeResourceIds = activeResourceIds(resources);
        return resources.stream()
                .map(resource -> ResourceResponseMapper.toSummary(
                        resource, effectiveStatus(resource, activeResourceIds), departmentName(resource.getDepartmentId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResourceDetailResponse getResource(Authentication authentication, Long id) {
        Resource resource = findVisible(authentication, id);
        return ResourceResponseMapper.toDetail(resource, effectiveStatus(resource), departmentName(resource.getDepartmentId()));
    }

    @Transactional(readOnly = true)
    public String getImagePath(Authentication authentication, Long id) {
        Resource resource = findVisible(authentication, id);
        if (resource.getImagePath() == null) {
            throw new ResourceNotFoundException(id);
        }
        return resource.getImagePath();
    }

    private Resource findVisible(Authentication authentication, Long id) {
        Long departmentId = studentDepartment(authentication);
        return resourceRepository
                .findByIdAndDeletedFalseAndStatusNot(id, ResourceStatus.INACTIVE)
                .filter(resource -> isVisible(resource, departmentId))
                .orElseThrow(() -> new ResourceNotFoundException(id));
    }

    /** Students see only their own department (assumption A5); null means no restriction. */
    private Long studentDepartment(Authentication authentication) {
        boolean student = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STUDENT".equals(authority.getAuthority()));
        if (!student) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName())
                .map(User::getDepartmentId)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
    }

    private static boolean isVisible(Resource resource, Long departmentId) {
        return departmentId == null || departmentId.equals(resource.getDepartmentId());
    }

    private Set<Long> activeResourceIds(List<Resource> resources) {
        List<Long> resourceIds = resources.stream().map(Resource::getId).toList();
        if (resourceIds.isEmpty()) {
            return Set.of();
        }
        return maintenanceWindowRepository.findActiveResourceIds(resourceIds, LocalDateTime.now()).stream()
                .collect(Collectors.toSet());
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
}
