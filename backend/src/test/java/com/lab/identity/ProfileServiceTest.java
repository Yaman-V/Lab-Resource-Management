package com.lab.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class ProfileServiceTest {
    private static final Authentication STUDENT_LOGIN = new TestingAuthenticationToken("student1@univ.edu", null);

    private final UserRepository users = mock(UserRepository.class);
    private final FacultyRepository faculties = mock(FacultyRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final ProfileService service = new ProfileService(users, faculties, departments, passwordEncoder);
    private User student;

    @BeforeEach
    void loggedInStudent() {
        student = new User("Student One", "student1@univ.edu", passwordEncoder.encode("OldSecret1!"),
                "S0001", 1L, 2L, Role.STUDENT);
        when(users.findByEmail("student1@univ.edu")).thenReturn(Optional.of(student));
    }

    @Test
    void showsProfileWithFacultyAndDepartmentNames() {
        Faculty engineering = mock(Faculty.class);
        when(engineering.getName()).thenReturn("Engineering");
        Department softwareEngineering = mock(Department.class);
        when(softwareEngineering.getName()).thenReturn("Software Engineering");
        when(faculties.findById(1L)).thenReturn(Optional.of(engineering));
        when(departments.findById(2L)).thenReturn(Optional.of(softwareEngineering));

        ProfileResponse profile = service.getProfile(STUDENT_LOGIN);

        assertThat(profile.fullName()).isEqualTo("Student One");
        assertThat(profile.universityId()).isEqualTo("S0001");
        assertThat(profile.facultyName()).isEqualTo("Engineering");
        assertThat(profile.departmentName()).isEqualTo("Software Engineering");
    }

    @Test
    void updatesNameAndKeepsPasswordWhenNoNewPasswordIsGiven() {
        String oldHash = student.getPasswordHash();

        ProfileResponse profile = service.updateProfile(STUDENT_LOGIN, new ProfileUpdateRequest("Student Renamed", null, null));

        assertThat(profile.fullName()).isEqualTo("Student Renamed");
        assertThat(student.getPasswordHash()).isEqualTo(oldHash);
    }

    @Test
    void changesPasswordWhenCurrentPasswordMatches() {
        service.updateProfile(STUDENT_LOGIN, new ProfileUpdateRequest("Student One", "OldSecret1!", "NewSecret1!"));

        assertThat(passwordEncoder.matches("NewSecret1!", student.getPasswordHash())).isTrue();
    }

    @Test
    void refusesPasswordChangeWithWrongOrMissingCurrentPassword() {
        String oldHash = student.getPasswordHash();

        assertWrongCurrentPassword(new ProfileUpdateRequest("Renamed", "WrongSecret1!", "NewSecret1!"));
        assertWrongCurrentPassword(new ProfileUpdateRequest("Renamed", null, "NewSecret1!"));
        assertThat(student.getPasswordHash()).isEqualTo(oldHash);
        assertThat(student.getFullName()).isEqualTo("Student One");
    }

    @Test
    void treatsDeletedUserAsLoggedOut() {
        User deleted = mock(User.class);
        when(deleted.isDeleted()).thenReturn(true);
        when(users.findByEmail("gone@univ.edu")).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> service.getProfile(new TestingAuthenticationToken("gone@univ.edu", null)))
                .isInstanceOfSatisfying(IdentityException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    private void assertWrongCurrentPassword(ProfileUpdateRequest request) {
        assertThatThrownBy(() -> service.updateProfile(STUDENT_LOGIN, request))
                .isInstanceOfSatisfying(IdentityException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("WRONG_CURRENT_PASSWORD"));
    }
}
