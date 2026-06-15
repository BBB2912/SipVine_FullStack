package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for POST /api/auth/forgot-password
 * User provides their registered email.
 * System generates a reset token and returns it in the response.
 * (In production this token would be emailed — for now returned directly)
 */
public class ForgotPasswordDTO {

    @NotBlank(message = "Email is required.")
    @Email(message = "A valid email address is required.")
    private String email;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
