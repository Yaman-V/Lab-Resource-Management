package com.lab.search;

import com.lab.resources.MaintenanceWindowRepository;
import com.lab.resources.Resource;
import com.lab.resources.ResourceRepository;
import com.lab.resources.ResourceStatus;
import com.lab.resources.ResourceSummaryResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceSearchService {
    private static final Specification<Resource> VISIBLE_IN_CATALOG = (root, query, cb) -> cb.and(
            cb.isFalse(root.get("deleted")), cb.notEqual(root.get("status"), ResourceStatus.INACTIVE));

    private final List<SearchStrategy> strategies;
    private final ResourceRepository resources;
    private final MaintenanceWindowRepository maintenanceWindows;

    public ResourceSearchService(List<SearchStrategy> strategies, ResourceRepository resources,
                                 MaintenanceWindowRepository maintenanceWindows) {
        this.strategies = strategies;
        this.resources = resources;
        this.maintenanceWindows = maintenanceWindows;
    }

    @Transactional(readOnly = true)
    public List<ResourceSummaryResponse> search(ResourceSearchCriteria criteria) {
        Specification<Resource> filters = strategies.stream()
                .map(strategy -> strategy.toSpecification(criteria))
                .filter(Objects::nonNull)
                .reduce(VISIBLE_IN_CATALOG, Specification::and);
        List<Resource> found = resources.findAll(filters, Sort.by("name")).stream()
                .filter(resource -> strategies.stream().allMatch(strategy -> strategy.matches(resource, criteria)))
                .toList();
        Set<Long> underMaintenance = found.isEmpty() ? Set.of() : Set.copyOf(maintenanceWindows.findActiveResourceIds(
                found.stream().map(Resource::getId).toList(), LocalDateTime.now()));
        return found.stream().map(resource -> toSummary(resource, underMaintenance)).toList();
    }

    /** Same status rule as the public catalog: an active maintenance window shows as UNDER_MAINTENANCE. */
    private static ResourceSummaryResponse toSummary(Resource resource, Set<Long> underMaintenance) {
        return new ResourceSummaryResponse(
                resource.getId(),
                resource.getType(),
                resource.getName(),
                resource.getDescription(),
                resource.getDepartmentId(),
                null,
                resource.getLocation(),
                resource.getCapacity(),
                underMaintenance.contains(resource.getId()) ? ResourceStatus.UNDER_MAINTENANCE : resource.getStatus(),
                resource.getOpenTime(),
                resource.getCloseTime(),
                resource.getImagePath() == null ? null : "/resources/" + resource.getId() + "/image",
                resource.getCategoryName());
    }
}
