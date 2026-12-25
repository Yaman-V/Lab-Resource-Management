package com.lab.identity;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class UserManagementController {
    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    public List<UserSummaryResponse> listUsers() {
        return userManagementService.listUsers();
    }

    @PostMapping("/{id}/block")
    public UserSummaryResponse block(Authentication authentication, @PathVariable Long id) {
        return userManagementService.block(authentication, id);
    }

    @PostMapping("/{id}/unblock")
    public UserSummaryResponse unblock(Authentication authentication, @PathVariable Long id) {
        return userManagementService.unblock(authentication, id);
    }

    @PutMapping("/{id}/role")
    public UserSummaryResponse changeRole(
            Authentication authentication, @PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return userManagementService.changeRole(authentication, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable Long id) {
        userManagementService.delete(authentication, id);
    }
}
