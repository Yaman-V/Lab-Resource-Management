package com.lab.identity;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import com.lab.identity.FacultyOption.DepartmentOption;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final UserRepository users;
    private final FacultyRepository faculties;
    private final DepartmentRepository departments;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(UserRepository users, FacultyRepository faculties,
                               DepartmentRepository departments, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.faculties = faculties;
        this.departments = departments;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<FacultyOption> listFacultyOptions() {
        Map<Long, List<DepartmentOption>> departmentsByFaculty = departments.findAllByOrderByNameAsc().stream()
                .collect(groupingBy(Department::getFacultyId,
                        mapping(d -> new DepartmentOption(d.getId(), d.getName()), toList())));
        return faculties.findAllByOrderByNameAsc().stream()
                .map(f -> new FacultyOption(f.getId(), f.getName(), departmentsByFaculty.getOrDefault(f.getId(), List.of())))
                .toList();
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
