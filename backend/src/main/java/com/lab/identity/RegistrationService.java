package com.lab.identity;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(UserRepository users, DepartmentRepository departments, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.departments = departments;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AccountResponse register(RegistrationRequest request) {
        if (users.existsByEmail(request.email())) {
            throw IdentityException.conflict("EMAIL_TAKEN", "This email is already registered");
        }
        if (users.existsByUniversityId(request.universityId())) {
            throw IdentityException.conflict("UNIVERSITY_ID_TAKEN", "This university ID is already registered");
        }
        if (!departments.existsByIdAndFacultyId(request.departmentId(), request.facultyId())) {
            throw IdentityException.badRequest("INVALID_DEPARTMENT", "The department does not belong to the selected faculty");
        }

        User user = new User(request.fullName(), request.email(), passwordEncoder.encode(request.password()),
                request.universityId(), request.facultyId(), request.departmentId(), request.role());
        return AccountResponse.from(users.save(user));
    }
}
