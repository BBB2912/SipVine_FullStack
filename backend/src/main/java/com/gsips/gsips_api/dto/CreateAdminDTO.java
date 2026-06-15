package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/**
 * Request body for POST /api/admin/create-admin
 * Only SUPER_ADMIN can call this endpoint.
 * Creates accounts with non-investor roles.
 */
@Schema(description = "Create admin/staff account — SUPER_ADMIN only")
public class CreateAdminDTO {

    @NotBlank(message = "Name is required.")
    @Schema(description = "Full name of the admin/staff member")
    private String name;

    @NotBlank(message = "Email is required.")
    @Email(message = "Valid email is required.")
    @Schema(description = "Work email address")
    private String email;

    @NotBlank(message = "Password is required.")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_#^])[A-Za-z\\d@$!%*?&_#^]{8,}$",
        message = "Password must be 8+ chars with uppercase, lowercase, number and special char."
    )
    @Schema(description = "Strong password for the account")
    private String password;

    @NotBlank(message = "Role name is required.")
    @Pattern(
        regexp = "admin|super_admin",
        message = "Role must be: admin or super_admin."
    )
    @Schema(description = "Role: admin | super_admin")
    private String roleName;

    @Pattern(regexp = "^[6-9]\\d{9}$",
             message = "Phone must be a valid 10-digit Indian mobile number.")
    @Schema(description = "Optional phone number")
    private String phone;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
