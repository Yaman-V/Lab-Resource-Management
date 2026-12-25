package com.lab.identity;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {
    private final UserRepository users;
    private final FacultyRepository faculties;
    private final DepartmentRepository departments;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(UserRepository users, FacultyRepository faculties,
                          DepartmentRepository departments, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.faculties = faculties;
        this.departments = departments;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Authentication authentication) {
        return toResponse(currentUser(authentication));
    }

    @Transactional
    public ProfileResponse updateProfile(Authentication authentication, ProfileUpdateRequest request) {
        User user = currentUser(authentication);
        if (request.newPassword() != null) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
                throw IdentityException.badRequest("WRONG_CURRENT_PASSWORD", "The current password is incorrect");
            }
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }
        user.setFullName(request.fullName());
        return toResponse(user);
    }

    private User currentUser(Authentication authentication) {
        return users.findByEmail(authentication.getName())
                .filter(user -> !user.isDeleted())
                .orElseThrow(() -> IdentityException.unauthorized("NOT_LOGGED_IN", "Please log in again"));
    }

    private ProfileResponse toResponse(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getUniversityId(),
                user.getRole(),
                user.getFacultyId(),
                faculties.findById(user.getFacultyId()).map(Faculty::getName).orElse(null),
                user.getDepartmentId(),
                departments.findById(user.getDepartmentId()).map(Department::getName).orElse(null),
                user.getCreatedAt());
    }
}
