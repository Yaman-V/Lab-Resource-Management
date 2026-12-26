package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class RegistrationServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final RegistrationService service =
            new RegistrationService(users, departments, passwordEncoder);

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
}
