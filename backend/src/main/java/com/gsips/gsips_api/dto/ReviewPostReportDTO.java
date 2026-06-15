package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for PUT /api/reports/{id}/review  (admin only)
 * Maps to PostReportService.updateStatus(...)
 */
public class ReviewPostReportDTO {

    @NotNull(message = "Reviewer ID is required.")
    private UUID reviewedBy;

    @NotBlank(message = "Status is required.")
    @Pattern(regexp = "reviewed|dismissed|actioned",
             message = "Status must be one of: reviewed, dismissed, actioned.")
    private String status;

    private String resolution;  // optional note from admin

    public UUID getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(UUID reviewedBy) { this.reviewedBy = reviewedBy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getResolution() { return resolution; }
    public void setResolution(String resolution) { this.resolution = resolution; }
}
