package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/accounts/{id}/status  (admin only)
 * Maps to AccountService.updateStatus(...)
 */
public class UpdateAccountStatusDTO {

    @NotBlank(message = "Status is required.")
    @Pattern(regexp = "active|suspended|deactivated",
             message = "Status must be one of: active, suspended, deactivated.")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
