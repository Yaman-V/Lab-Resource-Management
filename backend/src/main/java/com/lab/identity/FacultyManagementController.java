package com.lab.identity;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class FacultyManagementController {
    private final FacultyManagementService facultyManagementService;

    public FacultyManagementController(FacultyManagementService facultyManagementService) {
        this.facultyManagementService = facultyManagementService;
    }

    @GetMapping("/faculties")
    public List<FacultyResponse> listFaculties() {
        return facultyManagementService.listFaculties();
    }

    @PostMapping("/faculties")
    @ResponseStatus(HttpStatus.CREATED)
    public FacultyResponse createFaculty(@Valid @RequestBody NameRequest request) {
        return facultyManagementService.createFaculty(request);
    }

    @PutMapping("/faculties/{id}")
    public FacultyResponse renameFaculty(@PathVariable Long id, @Valid @RequestBody NameRequest request) {
        return facultyManagementService.renameFaculty(id, request);
    }

    @DeleteMapping("/faculties/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFaculty(@PathVariable Long id) {
        facultyManagementService.deleteFaculty(id);
    }

    @PostMapping("/faculties/{facultyId}/departments")
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse createDepartment(@PathVariable Long facultyId, @Valid @RequestBody NameRequest request) {
        return facultyManagementService.createDepartment(facultyId, request);
    }

    @PutMapping("/departments/{id}")
    public DepartmentResponse renameDepartment(@PathVariable Long id, @Valid @RequestBody NameRequest request) {
        return facultyManagementService.renameDepartment(id, request);
    }

    @DeleteMapping("/departments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDepartment(@PathVariable Long id) {
        facultyManagementService.deleteDepartment(id);
    }
}
