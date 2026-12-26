package com.lab.search;

import com.lab.resources.ResourceSummaryResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
@PreAuthorize("isAuthenticated()")
public class ResourceSearchController {
    private final ResourceSearchService resourceSearchService;

    public ResourceSearchController(ResourceSearchService resourceSearchService) {
        this.resourceSearchService = resourceSearchService;
    }

    @GetMapping("/resources")
    public List<ResourceSummaryResponse> searchResources(@Valid ResourceSearchCriteria criteria) {
        return resourceSearchService.search(criteria);
    }
}
