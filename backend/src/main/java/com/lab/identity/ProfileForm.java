package com.lab.identity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The profile page's form. A password field left empty arrives as "" and is kept as null. */
public class ProfileForm {
    @NotBlank @Size(max = 150) private String fullName;
    private String currentPassword;
    @ValidPassword private String newPassword;

    boolean hasOnlyOnePassword() {
        return (currentPassword == null) != (newPassword == null);
    }

    ProfileUpdateRequest toRequest() {
        return new ProfileUpdateRequest(fullName, currentPassword, newPassword);
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = emptyToNull(currentPassword); }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = emptyToNull(newPassword); }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
