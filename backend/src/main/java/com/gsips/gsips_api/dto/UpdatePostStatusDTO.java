package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/posts/{id}/status
 * Maps to PostService.updateStatus(...)
 */
public class UpdatePostStatusDTO {

    @NotBlank(message = "Status is required.")
    @Pattern(regexp = "active|flagged|removed|archived",
             message = "Status must be one of: active, flagged, removed, archived.")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
