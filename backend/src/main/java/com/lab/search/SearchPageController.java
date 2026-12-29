package com.lab.search;

import static java.util.stream.Collectors.toMap;

import com.lab.identity.DepartmentBean;
import com.lab.identity.FacultyBean;
import com.lab.identity.FacultyManagementService;
import com.lab.identity.PageErrors;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
class SearchPageController {
    private final ResourceSearchService resourceSearchService;
    private final FacultyManagementService facultyManagementService;

    SearchPageController(ResourceSearchService resourceSearchService, FacultyManagementService facultyManagementService) {
        this.resourceSearchService = resourceSearchService;
        this.facultyManagementService = facultyManagementService;
    }

    @GetMapping("/search")
    String search(@Valid @ModelAttribute("criteria") ResourceSearchCriteria criteria, BindingResult errors, Model model) {
        List<FacultyBean> faculties = FacultyBean.listOf(facultyManagementService.listFaculties());
        model.addAttribute("faculties", faculties);
        Map<Long, String> departmentNames = departmentNames(faculties);
        if (!errors.hasErrors() && criteria.facultyId() != null
                && faculties.stream().noneMatch(faculty -> faculty.getId().equals(criteria.facultyId()))) {
            errors.reject("faculty", "This faculty does not exist");
        }
        if (!errors.hasErrors() && criteria.departmentId() != null && !departmentNames.containsKey(criteria.departmentId())) {
            errors.reject("department", "This department does not exist");
        }
        if (errors.hasErrors()) {
            model.addAttribute("error", PageErrors.text(errors));
        } else {
            model.addAttribute("results", results(criteria, departmentNames));
        }
        return "search/search";
    }

    private List<SearchResultBean> results(ResourceSearchCriteria criteria, Map<Long, String> departmentNames) {
        return resourceSearchService.search(criteria).stream()
                .map(resource -> new SearchResultBean(resource, departmentNames.get(resource.departmentId())))
                .toList();
    }

    private static Map<Long, String> departmentNames(List<FacultyBean> faculties) {
        return faculties.stream()
                .flatMap(faculty -> faculty.getDepartments().stream())
                .collect(toMap(DepartmentBean::getId, DepartmentBean::getName));
    }
}
