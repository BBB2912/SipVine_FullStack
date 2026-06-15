package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Permission;
import com.gsips.gsips_api.entity.RolePermission;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Permissions",
     description = "Role-permission management — admin only")
@RestController
public class PermissionController extends BaseController {

    @Autowired private PermissionService permissionService;

    @Operation(summary = "Create a permission — admin only")
    @PostMapping("/api/permissions")
    public ResponseEntity<Permission> create(
            @RequestBody @Valid CreatePermissionDTO dto,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.status(201).body(permissionService.create(dto));
    }

    @Operation(summary = "Get all permissions — admin only")
    @GetMapping("/api/permissions")
    public ResponseEntity<List<Permission>> getAll(Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.ok(permissionService.getAll());
    }

    @Operation(summary = "Get permission by ID — admin only")
    @GetMapping("/api/permissions/{id}")
    public ResponseEntity<Permission> getById(
            @PathVariable UUID id,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.ok(permissionService.getById(id));
    }

    @Operation(summary = "Assign permission to role — admin only")
    @PutMapping("/api/roles/{roleId}/permissions")
    public ResponseEntity<RolePermission> upsertRolePermission(
            @PathVariable UUID roleId,
            @RequestBody @Valid UpsertRolePermissionDTO dto,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.ok(
                permissionService.upsertRolePermission(roleId, dto));
    }

    @Operation(summary = "Get permissions for a role — admin only")
    @GetMapping("/api/roles/{roleId}/permissions")
    public ResponseEntity<List<RolePermission>> getForRole(
            @PathVariable UUID roleId,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.ok(
                permissionService.getPermissionsForRole(roleId));
    }

    @Operation(summary = "Check role permission access")
    @GetMapping("/api/roles/{roleId}/permissions/check")
    public ResponseEntity<Map<String, Boolean>> check(
            @PathVariable UUID roleId,
            @RequestParam String pageKey,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.ok(Map.of(
                "canAccess", permissionService.hasAccess(roleId, pageKey),
                "canWrite",  permissionService.canWrite(roleId, pageKey)));
    }

    @Operation(summary = "Remove permission from role — admin only")
    @DeleteMapping("/api/roles/{roleId}/permissions/{permissionId}")
    public ResponseEntity<Void> deleteRolePermission(
            @PathVariable UUID roleId,
            @PathVariable UUID permissionId,
            Authentication auth) {
        enforceAdmin(auth);
        permissionService.deleteRolePermission(roleId, permissionId);
        return ResponseEntity.noContent().build();
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void enforceAdmin(Authentication auth) {
        if (!"SUPER_ADMIN".equals(getRoleName(auth)))
            throw new BusinessRuleException(
                    "Only admins can manage permissions.");
    }
}
