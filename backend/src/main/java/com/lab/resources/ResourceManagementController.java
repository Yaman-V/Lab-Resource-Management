package com.lab.resources;

import jakarta.validation.Valid;
import com.lab.identity.FacultyBean;
import com.lab.identity.FacultyManagementService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseStatus;

@Controller
@RequestMapping("/lab/resources")
@PreAuthorize("hasAnyRole('LAB_ADMIN', 'SYSTEM_ADMIN')")
public class ResourceManagementController {
    private final ResourceManagementService resourceManagementService;
    private final ResourceImageStorage imageStorage;
    private final FacultyManagementService facultyManagementService;
    private final CategoryManagementService categoryManagementService;

    public ResourceManagementController(
            ResourceManagementService resourceManagementService,
            ResourceImageStorage imageStorage,
            FacultyManagementService facultyManagementService,
            CategoryManagementService categoryManagementService) {
        this.resourceManagementService = resourceManagementService;
        this.imageStorage = imageStorage;
        this.facultyManagementService = facultyManagementService;
        this.categoryManagementService = categoryManagementService;
    }

    @GetMapping
    public String listResources(
            Authentication authentication,
            @RequestParam(required = false) Long maintenanceFor,
            Model model) {
        return managementPage(authentication, maintenanceFor, model);
    }

    @GetMapping("/new")
    public String newResource(
            Authentication authentication,
            @RequestParam(required = false) ResourceType type,
            Model model) {
        return resourceForm(authentication, new ResourceForm(type), null, null, model);
    }

    @GetMapping("/{id}/edit")
    public String editResource(Authentication authentication, @PathVariable Long id, Model model) {
        ResourceDetailResponse resource = resourceManagementService.getResource(authentication, id);
        return resourceForm(authentication, ResourceForm.from(resource), id, null, model);
    }

    @GetMapping("/{id}/history")
    public String reservationHistory(Authentication authentication, @PathVariable Long id, Model model) {
        model.addAttribute("resourceName", resourceManagementService.getResource(authentication, id).name());
        model.addAttribute("history", resourceManagementService.reservationHistory(authentication, id).stream()
                .map(ResourcePageView::history)
                .toList());
        model.addAttribute("noJavaScript", true);
        return "resources/history";
    }

    @GetMapping("/{id}/utilization")
    public String utilization(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Model model) {
        LocalDate last = to != null ? to : LocalDate.now();
        LocalDate first = from != null ? from : last.minusDays(29);
        model.addAttribute("resourceId", id);
        model.addAttribute("resourceName", resourceManagementService.getResource(authentication, id).name());
        model.addAttribute("from", first.toString());
        model.addAttribute("to", last.toString());
        try {
            // the "to" date is inclusive, so the range ends at the start of the next day
            model.addAttribute("report", ResourcePageView.utilization(resourceManagementService.utilization(
                    authentication, id, first.atStartOfDay(), last.plusDays(1).atStartOfDay())));
        } catch (ResourceRequestException ex) {
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("noJavaScript", true);
        return "resources/utilization";
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> getResourceImage(Authentication authentication, @PathVariable Long id) {
        String imagePath = resourceManagementService.getImagePath(authentication, id);
        if (imagePath == null) {
            return ResponseEntity.notFound().build();
        }
        return imageStorage.load(imagePath)
                .map(image -> ResponseEntity.ok()
                        .contentType(image.mediaType())
                        .body(image.content()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/create")
    public String createResource(
            Authentication authentication,
            @Valid @ModelAttribute("resourceForm") ResourceForm form,
            BindingResult bindingResult,
            @RequestParam(name = "image", required = false) MultipartFile image,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            addValidationErrors(model, bindingResult);
            return resourceForm(authentication, form, null, null, model);
        }
        String imagePath = null;
        boolean resourceCreated = false;
        try {
            imagePath = imageStorage.store(image);
            resourceManagementService.createResource(authentication, form.toRequest(), imagePath);
            resourceCreated = true;
            redirectAttributes.addFlashAttribute("notice", "Resource created.");
            return "redirect:/lab/resources";
        } catch (ResourceRequestException | ResourceConflictException ex) {
            return resourceForm(authentication, form, null, ex.getMessage(), model);
        } finally {
            if (!resourceCreated) {
                imageStorage.delete(imagePath);
            }
        }
    }

    @PostMapping("/{id}/update")
    public String updateResource(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @ModelAttribute("resourceForm") ResourceForm form,
            BindingResult bindingResult,
            @RequestParam(name = "image", required = false) MultipartFile image,
            @RequestParam(defaultValue = "false") boolean removeImage,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            addValidationErrors(model, bindingResult);
            return resourceForm(authentication, form, id, null, model);
        }
        if (removeImage && image != null && !image.isEmpty()) {
            return resourceForm(authentication, form, id, "Choose a new image or remove the current image, not both.", model);
        }
        String oldImagePath = resourceManagementService.getImagePath(authentication, id);
        String newImagePath = null;
        boolean imageChangeSaved = false;
        try {
            newImagePath = imageStorage.store(image);
            resourceManagementService.updateResource(
                    authentication, id, form.toRequest(), newImagePath, removeImage);
            imageChangeSaved = true;
            redirectAttributes.addFlashAttribute("notice", "Resource updated.");
            return "redirect:/lab/resources";
        } catch (ResourceRequestException | ResourceConflictException ex) {
            return resourceForm(authentication, form, id, ex.getMessage(), model);
        } finally {
            if (!imageChangeSaved) {
                imageStorage.delete(newImagePath);
            }
            if (imageChangeSaved && (newImagePath != null || removeImage)) {
                imageStorage.delete(oldImagePath);
            }
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteResource(
            Authentication authentication, @PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            resourceManagementService.deleteResource(authentication, id);
            redirectAttributes.addFlashAttribute("notice", "Resource deleted.");
        } catch (ResourceConflictException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("error", "Resource not found.");
        }
        return "redirect:/lab/resources";
    }

    @PostMapping("/{id}/status/{action}")
    public String changeStatus(
            Authentication authentication,
            @PathVariable Long id,
            @PathVariable String action,
            RedirectAttributes redirectAttributes) {
        try {
            switch (action) {
                case "activate" -> resourceManagementService.activate(authentication, id);
                case "deactivate" -> resourceManagementService.deactivate(authentication, id);
                case "unavailable" -> resourceManagementService.markUnavailable(authentication, id);
                case "available" -> resourceManagementService.markAvailable(authentication, id);
                default -> throw new ResourceRequestException("Unknown resource status action");
            }
            redirectAttributes.addFlashAttribute("notice", "Resource status updated.");
        } catch (ResourceConflictException | ResourceRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("error", "Resource not found.");
        }
        return "redirect:/lab/resources";
    }

    @PostMapping("/{id}/maintenance")
    public String createMaintenanceWindow(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @ModelAttribute("maintenanceForm") MaintenanceWindowForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            addValidationErrors(model, bindingResult);
            model.addAttribute("maintenanceForm", form);
            model.addAttribute("error", "Check the maintenance window dates and times.");
            return managementPage(authentication, id, model);
        }
        try {
            resourceManagementService.createMaintenanceWindow(authentication, id, form.toRequest());
            redirectAttributes.addFlashAttribute("notice", "Maintenance window scheduled.");
        } catch (ResourceConflictException | ResourceRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("error", "Resource not found.");
            return "redirect:/lab/resources";
        }
        return "redirect:/lab/resources?maintenanceFor=" + id;
    }

    @PostMapping("/{id}/maintenance/{windowId}/delete")
    public String deleteMaintenanceWindow(
            Authentication authentication,
            @PathVariable Long id,
            @PathVariable Long windowId,
            RedirectAttributes redirectAttributes) {
        try {
            resourceManagementService.deleteMaintenanceWindow(authentication, id, windowId);
            redirectAttributes.addFlashAttribute("notice", "Maintenance window deleted.");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("error", "Maintenance window not found.");
        }
        return "redirect:/lab/resources?maintenanceFor=" + id;
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleResourceNotFound(Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("error", "Not Found");
        model.addAttribute("noJavaScript", true);
        return "error";
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleAccessDenied(Model model) {
        model.addAttribute("status", 403);
        model.addAttribute("error", "Forbidden");
        model.addAttribute("noJavaScript", true);
        return "error";
    }

    private String resourceForm(
            Authentication authentication,
            ResourceForm form,
            Long editingId,
            String error,
            Model model) {
        model.addAttribute("resourceForm", form);
        model.addAttribute("editingId", editingId);
        model.addAttribute("systemAdmin", isSystemAdmin(authentication));
        model.addAttribute("categories", categoryManagementService.listCategories());
        if (isSystemAdmin(authentication) && editingId == null) {
            model.addAttribute("faculties", FacultyBean.listOf(facultyManagementService.listFaculties()));
        }
        if (!isSystemAdmin(authentication)) {
            form.setDepartmentName(resourceManagementService.departmentName(authentication));
        }
        model.addAttribute("formError", error);
        model.addAttribute("resourceTypeLabel", form.getType() == null
                ? "Choose a valid resource type"
                : ResourcePageView.label(form.getType().name()));
        model.addAttribute("resourceTypeKey", form.getType() == null ? "" : form.getType().name());
        model.addAttribute("resourceImageUrl",
                editingId == null || resourceManagementService.getImagePath(authentication, editingId) == null
                        ? null
                        : "/lab/resources/" + editingId + "/image");
        model.addAttribute("formAction", editingId == null
                ? "/lab/resources/create"
                : "/lab/resources/" + editingId + "/update");
        model.addAttribute("noJavaScript", true);
        return "resources/form";
    }

    private String managementPage(Authentication authentication, Long maintenanceFor, Model model) {
        model.addAttribute("resources", resourceManagementService.listResources(authentication).stream()
                .map(ResourcePageView::summary)
                .toList());
        model.addAttribute("maintenanceResourceId", maintenanceFor);
        model.addAttribute("maintenanceWindows", maintenanceFor == null
                ? List.of()
                : resourceManagementService.listMaintenanceWindows(authentication, maintenanceFor).stream()
                        .map(ResourcePageView::maintenance)
                        .toList());
        if (!model.containsAttribute("maintenanceForm")) {
            model.addAttribute("maintenanceForm", new MaintenanceWindowForm());
        }
        model.addAttribute("noJavaScript", true);
        return "resources/manage";
    }

    private static boolean isSystemAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_SYSTEM_ADMIN"));
    }

    private static void addValidationErrors(Model model, BindingResult bindingResult) {
        model.addAttribute("validationErrors", bindingResult.getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .toList());
    }
}
