package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/comments/{id}/status
 */
public class UpdateCommentStatusDTO {

    @NotBlank(message = "Status is required.")
    @Pattern(regexp = "active|removed|flagged",
             message = "Status must be one of: active, removed, flagged.")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
