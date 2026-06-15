package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;

/**
 * Request body for PUT /api/tickets/{id}/priority
 * Maps to TicketService.updatePriority(...)
 */
public class UpdateTicketPriorityDTO {

    @NotBlank(message = "Priority is required.")
    @Pattern(regexp = "low|medium|high|urgent",
             message = "Priority must be one of: low, medium, high, urgent.")
    private String priority;

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
}
