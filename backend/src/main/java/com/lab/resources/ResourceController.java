package com.lab.resources;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private final ResourceCatalogService resourceCatalogService;

    public ResourceController(ResourceCatalogService resourceCatalogService) {
        this.resourceCatalogService = resourceCatalogService;
    }

    @GetMapping
    public List<ResourceSummaryResponse> listResources() {
        return resourceCatalogService.listResources();
    }

    @GetMapping("/{id}")
    public ResourceDetailResponse getResource(@PathVariable Long id) {
        return resourceCatalogService.getResource(id);
    }
}
