package com.lab.identity;

import java.time.LocalDateTime;

public record ProfileResponse(
        Long id,
        String fullName,
        String email,
        String universityId,
        Role role,
        Long facultyId,
        String facultyName,
        Long departmentId,
        String departmentName,
        LocalDateTime createdAt) {
}
