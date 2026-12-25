package com.lab.identity;

import java.time.LocalDateTime;

public record UserSummaryResponse(
        Long id,
        String fullName,
        String email,
        String universityId,
        Role role,
        UserStatus status,
        Long facultyId,
        Long departmentId,
        LocalDateTime createdAt) {

    static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(user.getId(), user.getFullName(), user.getEmail(), user.getUniversityId(),
                user.getRole(), user.getStatus(), user.getFacultyId(), user.getDepartmentId(), user.getCreatedAt());
    }
}
