package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for POST /api/auth/login
 * emailOrPhone accepts either value — service resolves via findByEmailOrPhone
 */
public class LoginRequestDTO {

    @NotBlank(message = "Email or phone is required.")
    private String emailOrPhone;

    @NotBlank(message = "Password is required.")
    private String password;

    public String getEmailOrPhone() { return emailOrPhone; }
    public void setEmailOrPhone(String emailOrPhone) { this.emailOrPhone = emailOrPhone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
