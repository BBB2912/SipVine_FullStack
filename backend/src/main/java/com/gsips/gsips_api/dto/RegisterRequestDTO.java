package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/**
 * Request body for POST /api/auth/register
 *
 * roleId intentionally NOT here — all public registrations
 * are always assigned the investor role automatically.
 * Use POST /api/admin/create-admin to create non-investor accounts.
 */
@Schema(description = "Register new investor account — role is always investor")
public class RegisterRequestDTO {

    @NotBlank(message = "Name is required.")
    @Schema(description = "Full name")
    private String name;

    @NotBlank(message = "Email is required.")
    @Email(message = "A valid email address is required.")
    @Schema(description = "Email address — used for login")
    private String email;

    @Pattern(regexp = "^[6-9]\\d{9}$",
             message = "Phone must be a valid 10-digit Indian mobile number starting with 6-9.")
    @Schema(description = "Optional 10-digit Indian mobile number starting with 6-9")
    private String phone;

    @NotBlank(message = "Password is required.")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_#^])[A-Za-z\\d@$!%*?&_#^]{8,}$",
        message = "Password must be 8+ chars with uppercase, lowercase, number and special char."
    )
    @Schema(description = "Password — min 8 chars, must include uppercase, lowercase, number, special char")
    private String password;

    @Schema(description = "Optional city or location")
    private String location;

    @Schema(description = "Optional short bio")
    private String bio;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
