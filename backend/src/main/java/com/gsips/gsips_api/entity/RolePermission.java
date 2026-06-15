package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "role_permissions")
@IdClass(RolePermission.RolePermissionId.class)
public class RolePermission {

    @Id
    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    @Id
    @Column(name = "permission_id", nullable = false)
    private UUID permissionId;

    @Column(name = "can_access", nullable = false)
    private boolean canAccess = false;

    @Column(name = "can_write", nullable = false)
    private boolean canWrite = false;

    public RolePermission() {}

    public UUID getRoleId() { return roleId; }
    public void setRoleId(UUID roleId) { this.roleId = roleId; }
    public UUID getPermissionId() { return permissionId; }
    public void setPermissionId(UUID permissionId) { this.permissionId = permissionId; }
    public boolean isCanAccess() { return canAccess; }
    public void setCanAccess(boolean canAccess) { this.canAccess = canAccess; }
    public boolean isCanWrite() { return canWrite; }
    public void setCanWrite(boolean canWrite) { this.canWrite = canWrite; }

    // Composite PK class
    public static class RolePermissionId implements Serializable {
        private UUID roleId;
        private UUID permissionId;
        public RolePermissionId() {}
        public RolePermissionId(UUID roleId, UUID permissionId) { this.roleId = roleId; this.permissionId = permissionId; }
        @Override public boolean equals(Object o) {
            if (!(o instanceof RolePermissionId)) return false;
            RolePermissionId that = (RolePermissionId) o;
            return Objects.equals(roleId, that.roleId) && Objects.equals(permissionId, that.permissionId);
        }
        @Override public int hashCode() { return Objects.hash(roleId, permissionId); }
    }
}
