package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/accounts/{id}/profile
 * Maps to AccountService.updateProfile(...)
 */
public class UpdateProfileDTO {

    @NotBlank(message = "Name cannot be empty.")
    private String name;

    @Pattern(regexp = "^[6-9]\\d{9}$",
             message = "Phone must be a valid 10-digit Indian mobile number starting with 6-9.")
    private String phone;

    private String location;
    private String bio;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
