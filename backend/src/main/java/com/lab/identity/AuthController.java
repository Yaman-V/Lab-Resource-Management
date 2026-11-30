package com.lab.identity;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Login/logout are handled by Spring Security (see SecurityConfig).
 * Registration: Identity slice.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    // This is a DTO
    public record MeResponse(Long id, String fullName, String email, Role role) {
    }

    private final UserRepository users;

    public AuthController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/me")
    MeResponse me(Authentication auth) {
        User u = users.findByEmail(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)); // 401
        return new MeResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole()); // should we return a response
                                                                                      // entity, later? // For later
    }
}
