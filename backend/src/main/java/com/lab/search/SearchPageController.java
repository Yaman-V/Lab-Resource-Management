package com.lab.search;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toMap;

import com.lab.identity.DepartmentBean;
import com.lab.identity.FacultyBean;
import com.lab.identity.FacultyManagementService;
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
        if (errors.hasErrors()) {
            model.addAttribute("error", errors.getFieldErrors().stream()
                    .map(e -> e.getField() + ": " + (e.isBindingFailure() ? "invalid value" : e.getDefaultMessage()))
                    .collect(joining("\n")));
        } else {
            model.addAttribute("results", results(criteria, faculties));
        }
        return "search/search";
    }

    private List<SearchResultBean> results(ResourceSearchCriteria criteria, List<FacultyBean> faculties) {
        Map<Long, String> departmentNames = faculties.stream()
                .flatMap(faculty -> faculty.getDepartments().stream())
                .collect(toMap(DepartmentBean::getId, DepartmentBean::getName));
        return resourceSearchService.search(criteria).stream()
                .map(resource -> new SearchResultBean(resource, departmentNames.get(resource.departmentId())))
                .toList();
    }
}
