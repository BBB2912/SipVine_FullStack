package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.entity.AuditLog;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Audit Logs",
     description = "System audit logs — analyst and admin only")
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController extends BaseController {

    @Autowired private AuditLogService auditLogService;

    // All endpoints are analyst/admin only — blocked by SecurityConfig
    // Additional check in controller for defence-in-depth

    @Operation(summary = "Get all audit logs — analyst/admin only")
    @GetMapping
    public ResponseEntity<List<AuditLog>> getAll(Authentication auth) {
        enforceAnalystOrAdmin(auth);
        return ResponseEntity.ok(auditLogService.getAll());
    }

    @Operation(summary = "Get audit logs by actor")
    @GetMapping("/actor/{actorId}")
    public ResponseEntity<List<AuditLog>> getByActor(
            @PathVariable UUID actorId,
            Authentication auth) {
        enforceAnalystOrAdmin(auth);
        return ResponseEntity.ok(auditLogService.getByActor(actorId));
    }

    @Operation(summary = "Get audit logs by entity")
    @GetMapping("/entity/{entityType}/{entityId}")
    public ResponseEntity<List<AuditLog>> getByEntity(
            @PathVariable String entityType,
            @PathVariable UUID entityId,
            Authentication auth) {
        enforceAnalystOrAdmin(auth);
        return ResponseEntity.ok(auditLogService.getByEntity(entityType, entityId));
    }

    @Operation(summary = "Get audit logs by action")
    @GetMapping("/action/{action}")
    public ResponseEntity<List<AuditLog>> getByAction(
            @PathVariable String action,
            Authentication auth) {
        enforceAnalystOrAdmin(auth);
        return ResponseEntity.ok(auditLogService.getByAction(action));
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void enforceAnalystOrAdmin(Authentication auth) {
        String role = getRoleName(auth);
        if (!"ANALYST".equals(role) && !"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role))
            throw new BusinessRuleException(
                    "Only analysts and admins can view audit logs.");
    }
}
