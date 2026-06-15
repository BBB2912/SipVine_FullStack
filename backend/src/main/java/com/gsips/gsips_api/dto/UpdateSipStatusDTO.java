package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/sips/{id}/status
 * RESTful unified status transition endpoint.
 * Replaces separate /pause /resume /cancel /complete endpoints.
 * Those action endpoints are kept for backward compatibility.
 *
 * Status transitions allowed:
 *   active    → paused    (pause)
 *   paused    → active    (resume)
 *   active    → cancelled (cancel)
 *   paused    → cancelled (cancel)
 *   active    → completed (complete)
 */
@Schema(description = "Request body for SIP status transition")
public class UpdateSipStatusDTO {

    @NotBlank(message = "Status is required.")
    @Pattern(
        regexp = "active|paused|cancelled|completed",
        message = "Status must be one of: active, paused, cancelled, completed."
    )
    @Schema(description = "Target status: active | paused | cancelled | completed")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
