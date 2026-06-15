package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.PostReport;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.PostReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Post Reports",
     description = "Report inappropriate posts — moderator/admin review")
@RestController
public class PostReportController extends BaseController {

    @Autowired private PostReportService reportService;

    // ── REPORT — investor only ────────────────────────────────────────────────
    @Operation(summary = "Report a post",
               description = "INVESTOR only. ReportedBy extracted from JWT. One report per user per post.")
    @PostMapping("/api/posts/{postId}/reports")
    public ResponseEntity<PostReport> report(
            @PathVariable UUID postId,
            @RequestBody @Valid CreatePostReportDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"INVESTOR".equals(role) && !"SUPER_ADMIN".equals(role))
            throw new BusinessRuleException("Only investors can report posts.");
        dto.setReportedBy(getAccountId(auth));
        return ResponseEntity.status(201).body(reportService.report(postId, dto));
    }

    // ── GET BY POST — moderator/admin only ────────────────────────────────────
    @Operation(summary = "Get all reports for a post — moderator/admin only")
    @GetMapping("/api/posts/{postId}/reports")
    public ResponseEntity<List<PostReport>> getByPost(
            @PathVariable UUID postId,
            Authentication auth) {
        enforceModeratorAccess(auth);
        return ResponseEntity.ok(reportService.getByPost(postId));
    }

    // ── GET ALL — moderator/admin only ────────────────────────────────────────
    @Operation(summary = "Get all reports — moderator/admin only")
    @GetMapping("/api/reports")
    public ResponseEntity<List<PostReport>> getAll(Authentication auth) {
        enforceModeratorAccess(auth);
        return ResponseEntity.ok(reportService.getAll());
    }

    // ── GET BY STATUS — moderator/admin only ──────────────────────────────────
    @Operation(summary = "Get reports by status — moderator/admin only")
    @GetMapping("/api/reports/status/{status}")
    public ResponseEntity<List<PostReport>> getByStatus(
            @PathVariable String status,
            Authentication auth) {
        enforceModeratorAccess(auth);
        return ResponseEntity.ok(reportService.getByStatus(status));
    }

    // ── GET BY ID — moderator/admin only ─────────────────────────────────────
    @Operation(summary = "Get a single report by ID — moderator/admin only")
    @GetMapping("/api/reports/{id}")
    public ResponseEntity<PostReport> getById(
            @PathVariable UUID id,
            Authentication auth) {
        enforceModeratorAccess(auth);
        return ResponseEntity.ok(reportService.getById(id));
    }

    // ── REVIEW — moderator/admin only ────────────────────────────────────────
    @Operation(summary = "Review a report — moderator/admin only")
    @PutMapping("/api/reports/{id}/review")
    public ResponseEntity<PostReport> review(
            @PathVariable UUID id,
            @RequestBody @Valid ReviewPostReportDTO dto,
            Authentication auth) {
        enforceModeratorAccess(auth);
        return ResponseEntity.ok(reportService.review(id, dto));
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void enforceModeratorAccess(Authentication auth) {
        String role = getRoleName(auth);
        if (!"MODERATOR".equals(role) && !"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role))
            throw new BusinessRuleException(
                    "Only moderators and admins can access post reports.");
    }
}
