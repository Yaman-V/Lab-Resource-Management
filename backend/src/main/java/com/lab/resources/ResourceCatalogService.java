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
                .map(ResourceResponseMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResourceDetailResponse getResource(Long id) {
        Resource resource = resourceRepository
                .findByIdAndDeletedFalseAndStatusNot(id, ResourceStatus.INACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        return ResourceResponseMapper.toDetail(resource);
    }
}
