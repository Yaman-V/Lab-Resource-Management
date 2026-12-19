package com.lab.resources;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lab/resources")
@PreAuthorize("hasAnyRole('LAB_ADMIN', 'SYSTEM_ADMIN')")
public class ResourceManagementController {
    private final ResourceManagementService resourceManagementService;

    public ResourceManagementController(ResourceManagementService resourceManagementService) {
        this.resourceManagementService = resourceManagementService;
    }

    @GetMapping
    public List<ResourceSummaryResponse> listResources(Authentication authentication) {
        return resourceManagementService.listResources(authentication);
    }

    @GetMapping("/{id}")
    public ResourceDetailResponse getResource(Authentication authentication, @PathVariable Long id) {
        return resourceManagementService.getResource(authentication, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceDetailResponse createResource(
            Authentication authentication, @Valid @RequestBody ResourceWriteRequest request) {
        return resourceManagementService.createResource(authentication, request);
    }

    @PutMapping("/{id}")
    public ResourceDetailResponse updateResource(
            Authentication authentication, @PathVariable Long id, @Valid @RequestBody ResourceWriteRequest request) {
        return resourceManagementService.updateResource(authentication, id, request);
    }

    @DeleteMapping("/{id}")
    public void deleteResource(Authentication authentication, @PathVariable Long id) {
        resourceManagementService.deleteResource(authentication, id);
    }

    @PostMapping("/{id}/activate")
    public ResourceDetailResponse activate(Authentication authentication, @PathVariable Long id) {
        return resourceManagementService.activate(authentication, id);
    }

    @PostMapping("/{id}/deactivate")
    public ResourceDetailResponse deactivate(Authentication authentication, @PathVariable Long id) {
        return resourceManagementService.deactivate(authentication, id);
    }

    @PostMapping("/{id}/unavailable")
    public ResourceDetailResponse markUnavailable(Authentication authentication, @PathVariable Long id) {
        return resourceManagementService.markUnavailable(authentication, id);
    }

    @PostMapping("/{id}/available")
    public ResourceDetailResponse markAvailable(Authentication authentication, @PathVariable Long id) {
        return resourceManagementService.markAvailable(authentication, id);
    }

    @GetMapping("/{id}/maintenance")
    public List<MaintenanceWindowResponse> listMaintenanceWindows(
            Authentication authentication, @PathVariable Long id) {
        return resourceManagementService.listMaintenanceWindows(authentication, id);
    }

    @PostMapping("/{id}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceWindowResponse createMaintenanceWindow(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody MaintenanceWindowWriteRequest request) {
        return resourceManagementService.createMaintenanceWindow(authentication, id, request);
    }

    @DeleteMapping("/{id}/maintenance/{windowId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMaintenanceWindow(
            Authentication authentication, @PathVariable Long id, @PathVariable Long windowId) {
        resourceManagementService.deleteMaintenanceWindow(authentication, id, windowId);
    }
}
