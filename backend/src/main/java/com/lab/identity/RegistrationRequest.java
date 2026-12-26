package com.lab.identity;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @ValidPassword String password,
        @NotBlank @Size(max = 30) String universityId,
        @NotNull Long facultyId,
        @NotNull Long departmentId,
        @NotNull Role role) {

    public RegistrationRequest {
        fullName = trim(fullName);
        email = email == null ? null : User.normalizeEmail(email);
        universityId = trim(universityId);
    }

    @AssertTrue(message = "role must be STUDENT or FACULTY")
    public boolean isSelfRegistrationRole() {
        return role == null || role == Role.STUDENT || role == Role.FACULTY;
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
