package com.lab.resources;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceCatalogService {
    private final ResourceRepository resourceRepository;
    private final MaintenanceWindowRepository maintenanceWindowRepository;

    public ResourceCatalogService(
            ResourceRepository resourceRepository, MaintenanceWindowRepository maintenanceWindowRepository) {
        this.resourceRepository = resourceRepository;
        this.maintenanceWindowRepository = maintenanceWindowRepository;
    }

    @Transactional(readOnly = true)
    public List<ResourceSummaryResponse> listResources() {
        List<Resource> resources =
                resourceRepository.findByDeletedFalseAndStatusNotOrderByNameAsc(ResourceStatus.INACTIVE);
        Set<Long> activeResourceIds = activeResourceIds(resources);
        return resources.stream()
                .map(resource -> ResourceResponseMapper.toSummary(
                        resource, effectiveStatus(resource, activeResourceIds)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResourceDetailResponse getResource(Long id) {
        Resource resource = resourceRepository
                .findByIdAndDeletedFalseAndStatusNot(id, ResourceStatus.INACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        return ResourceResponseMapper.toDetail(resource, effectiveStatus(resource));
    }

    @Transactional(readOnly = true)
    public String getImagePath(Long id) {
        Resource resource = resourceRepository
                .findByIdAndDeletedFalseAndStatusNot(id, ResourceStatus.INACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        if (resource.getImagePath() == null) {
            throw new ResourceNotFoundException(id);
        }
        return resource.getImagePath();
    }

    private Set<Long> activeResourceIds(List<Resource> resources) {
        List<Long> resourceIds = resources.stream().map(Resource::getId).toList();
        if (resourceIds.isEmpty()) {
            return Set.of();
        }
        return maintenanceWindowRepository.findActiveResourceIds(resourceIds, LocalDateTime.now()).stream()
                .collect(Collectors.toSet());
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
