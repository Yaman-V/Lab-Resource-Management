package com.lab.resources;

import com.lab.identity.NameRequest;
import com.lab.identity.PageErrors;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Only system admins reach /admin/**, see SecurityConfig. */
@Controller
@RequestMapping("/admin/categories")
class CategoryPageController {
    private static final String BACK_TO_LIST = "redirect:/admin/categories";

    private final CategoryManagementService categoryManagementService;

    CategoryPageController(CategoryManagementService categoryManagementService) {
        this.categoryManagementService = categoryManagementService;
    }

    @GetMapping
    String categories(Model model) {
        model.addAttribute("categories", categoryManagementService.listCategories());
        return "resources/categories";
    }

    @PostMapping
    String create(@Valid NameRequest request) {
        categoryManagementService.createCategory(request);
        return BACK_TO_LIST;
    }

    @PostMapping("/{id}/rename")
    String rename(@PathVariable Long id, @Valid NameRequest request) {
        categoryManagementService.renameCategory(id, request);
        return BACK_TO_LIST;
    }

    @PostMapping("/{id}/delete")
    String delete(@PathVariable Long id) {
        categoryManagementService.deleteCategory(id);
        return BACK_TO_LIST;
    }

    @ExceptionHandler({ResourceConflictException.class, ResourceRequestException.class})
    String refused(RuntimeException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", ex.getMessage());
        return BACK_TO_LIST;
    }

    @ExceptionHandler
    String invalid(BindException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", PageErrors.text(ex));
        return BACK_TO_LIST;
    }
}
