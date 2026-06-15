package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for PUT /api/tickets/{id}/assign  (admin only)
 * Maps to TicketService.assignTicket(...)
 */
public class AssignTicketDTO {

    @NotNull(message = "Agent ID is required.")
    private UUID agentId;

    public UUID getAgentId() { return agentId; }
    public void setAgentId(UUID agentId) { this.agentId = agentId; }
}
