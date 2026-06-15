package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/accounts/{id}/password
 * Maps to AccountService.changePassword(...)
 */
public class ChangePasswordDTO {

    @NotBlank(message = "Current password is required.")
    private String currentPassword;

    @NotBlank(message = "New password is required.")
    @Size(min = 8, message = "New password must be at least 8 characters.")
    private String newPassword;

    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}
