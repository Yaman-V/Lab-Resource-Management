package com.lab.resources;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;

@Controller
public class ResourceController {
    private final ResourceCatalogService resourceCatalogService;
    private final ResourceImageStorage imageStorage;

    public ResourceController(ResourceCatalogService resourceCatalogService, ResourceImageStorage imageStorage) {
        this.resourceCatalogService = resourceCatalogService;
        this.imageStorage = imageStorage;
    }

    @GetMapping("/resources")
    public String listResources(Authentication authentication, Model model) {
        List<Map<String, Object>> resources = resourceCatalogService.listResources(authentication).stream()
                .map(ResourcePageView::summary)
                .toList();
        model.addAttribute("resources", resources);
        model.addAttribute("noJavaScript", true);
        return "resources/list";
    }

    @GetMapping("/resources/{id}")
    public String getResource(Authentication authentication, @PathVariable Long id, Model model) {
        model.addAttribute("resource", ResourcePageView.detail(resourceCatalogService.getResource(authentication, id)));
        model.addAttribute("noJavaScript", true);
        return "resources/detail";
    }

    @GetMapping("/resources/{id}/image")
    public ResponseEntity<byte[]> getResourceImage(Authentication authentication, @PathVariable Long id) {
        String imagePath = resourceCatalogService.getImagePath(authentication, id);
        return imageStorage.load(imagePath)
                .map(image -> ResponseEntity.ok()
                        .contentType(image.mediaType())
                        .body(image.content()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleResourceNotFound(Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("error", "Not Found");
        model.addAttribute("noJavaScript", true);
        return "error";
    }
}
