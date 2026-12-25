package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lab.identity.FacultyOption.DepartmentOption;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class RegistrationServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final FacultyRepository faculties = mock(FacultyRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final RegistrationService service =
            new RegistrationService(users, faculties, departments, passwordEncoder);

    @BeforeEach
    void departmentBelongsToFaculty() {
        when(departments.existsByIdAndFacultyId(10L, 1L)).thenReturn(true);
    }

    @Test
    void registersActiveUserWithNormalizedEmailAndHashedPassword() {
        when(users.save(any(User.class))).then(returnsFirstArg());

        AccountResponse response = service.register(request("  New.Student@Univ.EDU ", Role.STUDENT));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        User user = saved.getValue();
        assertThat(user.getEmail()).isEqualTo("new.student@univ.edu");
        assertThat(user.getFullName()).isEqualTo("New Student");
        assertThat(user.getUniversityId()).isEqualTo("S9999");
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getPasswordHash()).isNotEqualTo("Secret123!");
        assertThat(passwordEncoder.matches("Secret123!", user.getPasswordHash())).isTrue();
        assertThat(response.email()).isEqualTo("new.student@univ.edu");
    }

    @Test
    void rejectsEmailThatDiffersOnlyInCase() {
        when(users.existsByEmail("student1@univ.edu")).thenReturn(true);

        assertRejected(request("Student1@UNIV.edu", Role.STUDENT), HttpStatus.CONFLICT, "EMAIL_TAKEN");
    }

    @Test
    void rejectsDuplicateUniversityId() {
        when(users.existsByUniversityId("S9999")).thenReturn(true);

        assertRejected(request("new@univ.edu", Role.FACULTY), HttpStatus.CONFLICT, "UNIVERSITY_ID_TAKEN");
    }

    @Test
    void rejectsDepartmentOutsideSelectedFaculty() {
        RegistrationRequest request = new RegistrationRequest(
                "New Student", "new@univ.edu", "Secret123!", "S9999", 2L, 10L, Role.STUDENT);

        assertRejected(request, HttpStatus.BAD_REQUEST, "INVALID_DEPARTMENT");
    }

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

        assertThat(service.listFacultyOptions()).containsExactly(
                new FacultyOption(3L, "Arts", List.of()),
                new FacultyOption(1L, "Engineering", List.of(
                        new DepartmentOption(20L, "Computer Engineering"),
                        new DepartmentOption(10L, "Software Engineering"))),
                new FacultyOption(2L, "Science", List.of(new DepartmentOption(30L, "Chemistry"))));
    }

    private void assertRejected(RegistrationRequest request, HttpStatus status, String code) {
        assertThatThrownBy(() -> service.register(request))
                .isInstanceOfSatisfying(IdentityException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(status);
                    assertThat(ex.getCode()).isEqualTo(code);
                });
        verify(users, never()).save(any());
    }

    private static RegistrationRequest request(String email, Role role) {
        return new RegistrationRequest(" New Student ", email, "Secret123!", " S9999 ", 1L, 10L, role);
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
