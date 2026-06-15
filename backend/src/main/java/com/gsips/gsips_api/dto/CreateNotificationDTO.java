package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for POST /api/notifications  (system/internal use)
 * Maps to NotificationService.createNotification(...)
 */
public class CreateNotificationDTO {

    @NotNull(message = "Account ID is required.")
    private UUID accountId;

    @NotNull(message = "Notification type ID is required.")
    private UUID typeId;

    @NotBlank(message = "Title is required.")
    private String title;

    private String body;        // nullable
    private String linkKey;     // nullable — frontend route hint
    private UUID entityId;      // nullable — polymorphic reference

    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public UUID getTypeId() { return typeId; }
    public void setTypeId(UUID typeId) { this.typeId = typeId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getLinkKey() { return linkKey; }
    public void setLinkKey(String linkKey) { this.linkKey = linkKey; }
    public UUID getEntityId() { return entityId; }
    public void setEntityId(UUID entityId) { this.entityId = entityId; }
}
