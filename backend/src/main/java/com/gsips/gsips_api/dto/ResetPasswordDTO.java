package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for POST /api/auth/reset-password
 * User provides token received from forgot-password + new password.
 */
public class ResetPasswordDTO {

    @NotBlank(message = "Reset token is required.")
    private String token;

    @NotBlank(message = "New password is required.")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_#^])[A-Za-z\\d@$!%*?&_#^]{8,}$",
        message = "Password must be at least 8 characters and contain uppercase, " +
                  "lowercase, number and special character (@$!%*?&_#^)."
    )
    private String newPassword;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}
