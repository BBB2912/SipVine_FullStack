package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for POST /api/posts/{postId}/reports
 *
 * reportedBy intentionally removed — set from JWT in PostReportController.
 * DB enforces UNIQUE(post_id, reported_by) — duplicate returns 409.
 */
@Schema(description = "Report a post — your account ID is taken from JWT automatically")
public class CreatePostReportDTO {

    // reportedBy is NOT exposed to client — injected from JWT in controller
    @Schema(hidden = true)
    private UUID reportedBy;

    @NotBlank(message = "Reason is required.")
    @Schema(description = "Reason for reporting e.g. Spam, Misleading, Abusive")
    private String reason;

    @Schema(description = "Optional additional details about the report")
    private String notes;

    public UUID getReportedBy() { return reportedBy; }
    public void setReportedBy(UUID reportedBy) { this.reportedBy = reportedBy; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
