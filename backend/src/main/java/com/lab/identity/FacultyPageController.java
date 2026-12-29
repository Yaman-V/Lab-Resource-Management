package com.lab.identity;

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

@Controller
@RequestMapping("/admin")
class FacultyPageController {
    private static final String BACK_TO_LIST = "redirect:/admin/faculties";

    private final FacultyManagementService facultyManagementService;

    FacultyPageController(FacultyManagementService facultyManagementService) {
        this.facultyManagementService = facultyManagementService;
    }

    @GetMapping("/faculties")
    String faculties(Model model) {
        model.addAttribute("faculties", FacultyBean.listOf(facultyManagementService.listFaculties()));
        return "identity/faculties";
    }

    @PostMapping("/faculties")
    String createFaculty(@Valid NameRequest request) {
        facultyManagementService.createFaculty(request);
        return BACK_TO_LIST;
    }

    @PostMapping("/faculties/{id}/rename")
    String renameFaculty(@PathVariable Long id, @Valid NameRequest request) {
        facultyManagementService.renameFaculty(id, request);
        return BACK_TO_LIST;
    }

    @PostMapping("/faculties/{id}/delete")
    String deleteFaculty(@PathVariable Long id) {
        facultyManagementService.deleteFaculty(id);
        return BACK_TO_LIST;
    }

    @PostMapping("/faculties/{facultyId}/departments")
    String createDepartment(@PathVariable Long facultyId, @Valid NameRequest request) {
        facultyManagementService.createDepartment(facultyId, request);
        return BACK_TO_LIST;
    }

    @PostMapping("/departments/{id}/rename")
    String renameDepartment(@PathVariable Long id, @Valid NameRequest request) {
        facultyManagementService.renameDepartment(id, request);
        return BACK_TO_LIST;
    }

    @PostMapping("/departments/{id}/delete")
    String deleteDepartment(@PathVariable Long id) {
        facultyManagementService.deleteDepartment(id);
        return BACK_TO_LIST;
    }

    @ExceptionHandler
    String refused(IdentityException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", ex.getMessage());
        return BACK_TO_LIST;
    }

    @ExceptionHandler
    String invalid(BindException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", PageErrors.text(ex));
        return BACK_TO_LIST;
    }
}
