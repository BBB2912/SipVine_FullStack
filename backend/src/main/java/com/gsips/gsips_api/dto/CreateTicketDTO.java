package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for POST /api/tickets
 *
 * accountId intentionally removed — set from JWT in TicketController.
 */
@Schema(description = "Raise support ticket — accountId is taken from your JWT token automatically")
public class CreateTicketDTO {

    // accountId is NOT exposed to client — injected from JWT in controller
    @Schema(hidden = true)
    private UUID accountId;

    @NotNull(message = "Category ID is required.")
    @Schema(description = "Ticket category ID — get from GET /api/ticket-categories")
    private UUID categoryId;

    @NotBlank(message = "Subject cannot be blank.")
    @Size(min = 5, message = "Subject must be at least 5 characters.")
    @Schema(description = "Brief description of the issue — minimum 5 characters")
    private String subject;

    @NotBlank(message = "Description cannot be blank.")
    @Size(min = 20, message = "Please describe your issue in at least 20 characters.")
    @Schema(description = "Full description of the issue. Explain what happened, which SIP is affected, and what you expected.")
    private String description;

    // Priority is assigned randomly by the server — not sent by client
    // This field is kept for internal use only and ignored if sent
    @Schema(description = "Priority assigned by server: low | medium | high | urgent", accessMode = Schema.AccessMode.READ_ONLY)
    private String priority;

    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
}
