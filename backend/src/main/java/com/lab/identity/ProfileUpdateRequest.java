package com.lab.identity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Leave newPassword out to keep the current password. */
public record ProfileUpdateRequest(
        @NotBlank @Size(max = 150) String fullName,
        String currentPassword,
        @ValidPassword String newPassword) {

    public ProfileUpdateRequest {
        fullName = fullName == null ? null : fullName.trim();
    }
}
