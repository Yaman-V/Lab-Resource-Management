package com.lab.identity;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Duplicate names and deleting a faculty or department that is still used are caught by the
 * database constraints (unique names, foreign keys from users, departments and resources),
 * so every table that refers to them is covered without listing them here.
 */
@Service
public class FacultyManagementService {
    private final FacultyRepository faculties;
    private final DepartmentRepository departments;

    public FacultyManagementService(FacultyRepository faculties, DepartmentRepository departments) {
        this.faculties = faculties;
        this.departments = departments;
    }

    @Transactional(readOnly = true)
    public List<FacultyResponse> listFaculties() {
        Map<Long, List<DepartmentResponse>> departmentsByFaculty = departments.findAllByOrderByNameAsc().stream()
                .collect(groupingBy(Department::getFacultyId, mapping(DepartmentResponse::from, toList())));
        return faculties.findAllByOrderByNameAsc().stream()
                .map(f -> new FacultyResponse(f.getId(), f.getName(), departmentsByFaculty.getOrDefault(f.getId(), List.of())))
                .toList();
    }

    @Transactional
    public FacultyResponse createFaculty(NameRequest request) {
        Faculty faculty = new Faculty(request.name());
        writeOrConflict(() -> faculties.saveAndFlush(faculty), "FACULTY_NAME_TAKEN", "A faculty with this name already exists");
        return new FacultyResponse(faculty.getId(), faculty.getName(), List.of());
    }

    @Transactional
    public FacultyResponse renameFaculty(Long id, NameRequest request) {
        Faculty faculty = findFaculty(id);
        faculty.setName(request.name());
        writeOrConflict(faculties::flush, "FACULTY_NAME_TAKEN", "A faculty with this name already exists");
        return new FacultyResponse(faculty.getId(), faculty.getName(),
                departments.findByFacultyIdOrderByNameAsc(id).stream().map(DepartmentResponse::from).toList());
    }

    @Transactional
    public void deleteFaculty(Long id) {
        faculties.delete(findFaculty(id));
        writeOrConflict(faculties::flush, "FACULTY_IN_USE", "The faculty is still used by departments or users (deleted users keep their history)");
    }

    @Transactional
    public DepartmentResponse createDepartment(Long facultyId, NameRequest request) {
        findFaculty(facultyId);
        Department department = new Department(facultyId, request.name());
        writeOrConflict(() -> departments.saveAndFlush(department),
                "DEPARTMENT_NAME_TAKEN", "This faculty already has a department with this name");
        return DepartmentResponse.from(department);
    }

    @Transactional
    public DepartmentResponse renameDepartment(Long id, NameRequest request) {
        Department department = findDepartment(id);
        department.setName(request.name());
        writeOrConflict(departments::flush,
                "DEPARTMENT_NAME_TAKEN", "This faculty already has a department with this name");
        return DepartmentResponse.from(department);
    }

    @Transactional
    public void deleteDepartment(Long id) {
        departments.delete(findDepartment(id));
        writeOrConflict(departments::flush, "DEPARTMENT_IN_USE", "The department is still used by users or resources (deleted ones keep their history)");
    }

    private Faculty findFaculty(Long id) {
        return faculties.findById(id)
                .orElseThrow(() -> IdentityException.notFound("FACULTY_NOT_FOUND", "Faculty not found"));
    }

    private Department findDepartment(Long id) {
        return departments.findById(id)
                .orElseThrow(() -> IdentityException.notFound("DEPARTMENT_NOT_FOUND", "Department not found"));
    }

    private static void writeOrConflict(Runnable write, String code, String message) {
        try {
            write.run();
        } catch (DataIntegrityViolationException ex) {
            throw IdentityException.conflict(code, message);
        } catch (OptimisticLockingFailureException ex) {
            throw IdentityException.notFound("ALREADY_DELETED", "It was just deleted by someone else");
        }
    }
}
