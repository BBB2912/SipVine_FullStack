package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Permission;
import com.gsips.gsips_api.entity.RolePermission;
import java.util.List;
import java.util.UUID;

public interface PermissionService {
    Permission create(CreatePermissionDTO dto);
    Permission getById(UUID id);
    List<Permission> getAll();
    RolePermission upsertRolePermission(UUID roleId, UpsertRolePermissionDTO dto);
    List<RolePermission> getPermissionsForRole(UUID roleId);
    boolean hasAccess(UUID roleId, String pageKey);
    boolean canWrite(UUID roleId, String pageKey);
    void deleteRolePermission(UUID roleId, UUID permissionId);
}
