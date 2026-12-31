package com.lab.identity;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
class RegistrationPageController {
    private final RegistrationService registrationService;
    private final FacultyManagementService facultyManagementService;
    private final Validator validator;

    RegistrationPageController(RegistrationService registrationService,
                               FacultyManagementService facultyManagementService, Validator validator) {
        this.registrationService = registrationService;
        this.facultyManagementService = facultyManagementService;
        this.validator = validator;
    }

    @GetMapping("/register")
    String register(Model model) {
        return showForm(model, facultyManagementService.listFaculties());
    }

    @PostMapping("/register")
    String register(@ModelAttribute("form") RegistrationForm form, BindingResult formErrors, Model model,
                    HttpServletRequest httpRequest) {
        List<FacultyResponse> faculties = facultyManagementService.listFaculties();
        Long facultyId = facultyOf(form.getDepartmentId(), faculties);
        if (facultyId == null && !formErrors.hasErrors()) {
            formErrors.reject("department", "Choose a department from the list");
        }
        RegistrationRequest request = form.toRequest(facultyId);
        Errors errors = formErrors;
        if (!errors.hasErrors()) {
            errors = new BeanPropertyBindingResult(request, "request");
            validator.validate(request, errors);
        }
        if (errors.hasErrors()) {
            model.addAttribute("error", PageErrors.text(errors));
            return showForm(model, faculties);
        }
        try {
            registrationService.register(request);
        } catch (IdentityException ex) {
            model.addAttribute("error", ex.getMessage());
            return showForm(model, faculties);
        } catch (DataIntegrityViolationException ex) { // the same details were registered at the same moment
            model.addAttribute("error", "This email or university ID is already registered");
            return showForm(model, faculties);
        }
        try {
            PageLogin.login(httpRequest, request.email(), request.password());
        } catch (ServletException ex) { // the account exists, so the visitor can still log in by hand
            return "redirect:/login?registered=true";
        }
        return "redirect:/";
    }

    private static String showForm(Model model, List<FacultyResponse> faculties) {
        model.addAttribute("faculties", FacultyBean.listOf(faculties));
        return "identity/register";
    }

    private static Long facultyOf(Long departmentId, List<FacultyResponse> faculties) {
        return faculties.stream()
                .flatMap(faculty -> faculty.departments().stream())
                .filter(department -> department.id().equals(departmentId))
                .map(DepartmentResponse::facultyId)
                .findFirst().orElse(null);
    }
}
