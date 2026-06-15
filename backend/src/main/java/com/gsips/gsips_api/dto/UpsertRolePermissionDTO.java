package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

/**
 * Request body for PUT /api/roles/{roleId}/permissions  (super_admin only)
 * Maps to RolePermissionService.upsert(...)
 */
public class UpsertRolePermissionDTO {

    @NotNull(message = "Permission ID is required.")
    private UUID permissionId;

    private boolean canAccess = false;
    private boolean canWrite  = false;

    public UUID getPermissionId() { return permissionId; }
    public void setPermissionId(UUID permissionId) { this.permissionId = permissionId; }
    public boolean isCanAccess() { return canAccess; }
    public void setCanAccess(boolean canAccess) { this.canAccess = canAccess; }
    public boolean isCanWrite() { return canWrite; }
    public void setCanWrite(boolean canWrite) { this.canWrite = canWrite; }
}
