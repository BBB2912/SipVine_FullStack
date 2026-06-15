package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Used internally by services to log state changes.
 * Not exposed as a public API endpoint.
 * Maps to AuditLogService.log(...)
 */
public class CreateAuditLogDTO {

    // null = system/cron action
    private UUID actorId;

    @NotBlank(message = "Actor type is required.")
    @Pattern(regexp = "user|admin|system",
             message = "Actor type must be one of: user, admin, system.")
    private String actorType;

    @NotBlank(message = "Action is required.")
    private String action;          // e.g. ACCOUNT_CREATED, SIP_PAUSED

    @NotBlank(message = "Entity type is required.")
    private String entityType;      // e.g. account, sip, ticket

    @NotNull(message = "Entity ID is required.")
    private UUID entityId;

    private String oldValues;       // JSON string of changed fields before
    private String newValues;       // JSON string of changed fields after
    private String ipAddress;

    public UUID getActorId() { return actorId; }
    public void setActorId(UUID actorId) { this.actorId = actorId; }
    public String getActorType() { return actorType; }
    public void setActorType(String actorType) { this.actorType = actorType; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public UUID getEntityId() { return entityId; }
    public void setEntityId(UUID entityId) { this.entityId = entityId; }
    public String getOldValues() { return oldValues; }
    public void setOldValues(String oldValues) { this.oldValues = oldValues; }
    public String getNewValues() { return newValues; }
    public void setNewValues(String newValues) { this.newValues = newValues; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
}
