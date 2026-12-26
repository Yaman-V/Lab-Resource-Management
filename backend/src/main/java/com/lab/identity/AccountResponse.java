package com.lab.identity;

public record AccountResponse(Long id, String fullName, String email, Role role) {
    static AccountResponse from(User user) {
        return new AccountResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
