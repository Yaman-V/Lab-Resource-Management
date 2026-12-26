package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;

class FacultyManagementServiceTest {
    private final FacultyRepository faculties = mock(FacultyRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final FacultyManagementService service = new FacultyManagementService(faculties, departments);

    @Test
    void groupsDepartmentsUnderTheirFaculty() {
        List<Faculty> facultiesByName = List.of(
                faculty(3L, "Arts"), faculty(1L, "Engineering"), faculty(2L, "Science"));
        List<Department> departmentsByName = List.of(
                department(30L, 2L, "Chemistry"),
                department(20L, 1L, "Computer Engineering"),
                department(10L, 1L, "Software Engineering"));
        when(faculties.findAllByOrderByNameAsc()).thenReturn(facultiesByName);
        when(departments.findAllByOrderByNameAsc()).thenReturn(departmentsByName);

        assertThat(service.listFaculties()).containsExactly(
                new FacultyResponse(3L, "Arts", List.of()),
                new FacultyResponse(1L, "Engineering", List.of(
                        new DepartmentResponse(20L, 1L, "Computer Engineering"),
                        new DepartmentResponse(10L, 1L, "Software Engineering"))),
                new FacultyResponse(2L, "Science", List.of(new DepartmentResponse(30L, 2L, "Chemistry"))));
    }

    @Test
    void renamesFaculty() {
        Faculty science = new Faculty("Science");
        when(faculties.findById(2L)).thenReturn(Optional.of(science));

        service.renameFaculty(2L, new NameRequest("  Natural Sciences "));

        assertThat(science.getName()).isEqualTo("Natural Sciences");
    }

    @Test
    void reportsDuplicateFacultyName() {
        when(faculties.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("faculties_name_key"));

        assertRejected(() -> service.createFaculty(new NameRequest("Science")), HttpStatus.CONFLICT, "FACULTY_NAME_TAKEN");
    }

    @Test
    void refusesToDeleteFacultyStillInUse() {
        when(faculties.findById(1L)).thenReturn(Optional.of(new Faculty("Engineering")));
        doThrow(new DataIntegrityViolationException("departments_faculty_id_fkey")).when(faculties).flush();

        assertRejected(() -> service.deleteFaculty(1L), HttpStatus.CONFLICT, "FACULTY_IN_USE");
        verify(faculties).delete(any(Faculty.class));
    }

    @Test
    void refusesToDeleteDepartmentStillInUse() {
        when(departments.findById(1L)).thenReturn(Optional.of(new Department(1L, "Software Engineering")));
        doThrow(new DataIntegrityViolationException("users_department_id_fkey")).when(departments).flush();

        assertRejected(() -> service.deleteDepartment(1L), HttpStatus.CONFLICT, "DEPARTMENT_IN_USE");
        verify(departments).delete(any(Department.class));
    }

    @Test
    void createsDepartmentUnderItsFaculty() {
        when(faculties.findById(1L)).thenReturn(Optional.of(new Faculty("Engineering")));
        when(departments.saveAndFlush(any())).then(returnsFirstArg());

        DepartmentResponse created = service.createDepartment(1L, new NameRequest(" Robotics "));

        assertThat(created.facultyId()).isEqualTo(1L);
        assertThat(created.name()).isEqualTo("Robotics");
    }

    @Test
    void reportsDuplicateDepartmentNameOnRename() {
        when(departments.findById(2L)).thenReturn(Optional.of(new Department(1L, "Computer Engineering")));
        doThrow(new DataIntegrityViolationException("departments_faculty_id_name_key")).when(departments).flush();

        assertRejected(() -> service.renameDepartment(2L, new NameRequest("Software Engineering")),
                HttpStatus.CONFLICT, "DEPARTMENT_NAME_TAKEN");
    }

    @Test
    void reportsRowDeletedByAnotherAdminAsNotFound() {
        when(departments.findById(2L)).thenReturn(Optional.of(new Department(1L, "Computer Engineering")));
        doThrow(new OptimisticLockingFailureException("0 rows deleted")).when(departments).flush();

        assertRejected(() -> service.deleteDepartment(2L), HttpStatus.NOT_FOUND, "ALREADY_DELETED");
    }

    @Test
    void refusesDepartmentForUnknownFaculty() {
        assertRejected(() -> service.createDepartment(99L, new NameRequest("Physics")),
                HttpStatus.NOT_FOUND, "FACULTY_NOT_FOUND");
        assertRejected(() -> service.renameDepartment(99L, new NameRequest("Physics")),
                HttpStatus.NOT_FOUND, "DEPARTMENT_NOT_FOUND");
    }

    private static void assertRejected(Runnable action, HttpStatus status, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(IdentityException.class, ex -> {
            assertThat(ex.getStatus()).isEqualTo(status);
            assertThat(ex.getCode()).isEqualTo(code);
        });
    }

    private static Faculty faculty(Long id, String name) {
        Faculty faculty = mock(Faculty.class);
        when(faculty.getId()).thenReturn(id);
        when(faculty.getName()).thenReturn(name);
        return faculty;
    }

    private static Department department(Long id, Long facultyId, String name) {
        Department department = mock(Department.class);
        when(department.getId()).thenReturn(id);
        when(department.getFacultyId()).thenReturn(facultyId);
        when(department.getName()).thenReturn(name);
        return department;
    }
}
