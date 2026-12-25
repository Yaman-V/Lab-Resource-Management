package com.lab.identity;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Login/logout are handled by Spring Security (see SecurityConfig). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final RegistrationService registrationService;
    private final FacultyManagementService facultyManagementService;

    public AuthController(UserRepository users, RegistrationService registrationService,
                          FacultyManagementService facultyManagementService) {
        this.users = users;
        this.registrationService = registrationService;
        this.facultyManagementService = facultyManagementService;
    }

    @GetMapping("/me")
    AccountResponse me(Authentication auth) {
        return users.findByEmail(auth.getName())
                .map(AccountResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    /** The registration form's faculty and department choices. Served on the register path because it is public. */
    @GetMapping("/register")
    List<FacultyResponse> registrationOptions() {
        return facultyManagementService.listFaculties();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse register(@Valid @RequestBody RegistrationRequest request) {
        return registrationService.register(request);
    }
}
