package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/tickets/{id}/status
 * Maps to TicketService.updateTicketStatus(...)
 */
public class UpdateTicketStatusDTO {

    @NotBlank(message = "Status is required.")
    @Pattern(regexp = "open|in_progress|awaiting_user|resolved|closed",
             message = "Status must be one of: open, in_progress, awaiting_user, resolved, closed.")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
