package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for POST /api/tickets/{ticketId}/messages
 *
 * senderId and senderType are NOT in the Swagger form —
 * they are set from JWT in TicketMessageController.
 */
@Schema(description = "Send a ticket message — senderId set from JWT automatically")
public class CreateTicketMessageDTO {

    @Schema(hidden = true)
    private UUID senderId;

    @Schema(hidden = true)
    private String senderType;

    @NotBlank(message = "Message cannot be blank.")
    @Schema(description = "Message content")
    private String message;

    @Schema(description = "True for internal admin notes — invisible to investor. Default false.")
    private boolean isInternal = false;

    public UUID getSenderId() { return senderId; }
    public void setSenderId(UUID senderId) { this.senderId = senderId; }
    public String getSenderType() { return senderType; }
    public void setSenderType(String senderType) { this.senderType = senderType; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isInternal() { return isInternal; }
    public void setInternal(boolean isInternal) { this.isInternal = isInternal; }
}
