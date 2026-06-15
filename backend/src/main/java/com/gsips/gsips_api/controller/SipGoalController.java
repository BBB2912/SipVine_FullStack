package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Sip;
import com.gsips.gsips_api.entity.SipGoal;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.SipGoalService;
import com.gsips.gsips_api.service.interfaces.SipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "SIP Goals",
     description = "Goal management — investor sees own goals, admin sees all goals")
@RestController
public class SipGoalController extends BaseController {

    @Autowired private SipGoalService sipGoalService;
    @Autowired private SipService     sipService;

    // ── ADD GOAL — own SIP only ───────────────────────────────────────────────
    @Operation(summary = "Add a goal to a SIP",
               description = "INVESTOR: own SIPs only. ADMIN: any SIP.")
    @PostMapping("/api/sips/{sipId}/goals")
    public ResponseEntity<SipGoal> addGoal(
            @PathVariable UUID sipId,
            @RequestBody @Valid CreateSipGoalDTO dto,
            Authentication auth) {
        verifySipOwnership(sipId, auth);
        return ResponseEntity.status(201).body(sipGoalService.addGoal(sipId, dto));
    }

    // ── GET BY SIP — own SIP only ─────────────────────────────────────────────
    @Operation(summary = "Get goals for a SIP",
               description = "INVESTOR: own SIPs only. ADMIN: any SIP.")
    @GetMapping("/api/sips/{sipId}/goals")
    public ResponseEntity<List<SipGoal>> getBySip(
            @PathVariable UUID sipId,
            Authentication auth) {
        verifySipOwnership(sipId, auth);
        return ResponseEntity.ok(sipGoalService.getBySip(sipId));
    }

    // ── GET ALL — role based ──────────────────────────────────────────────────
    @Operation(summary = "Get all goals",
               description = "INVESTOR: own goals across all their SIPs.\n" +
                             "ADMIN/ANALYST: all goals on the platform.")
    @GetMapping("/api/goals")
    public ResponseEntity<List<SipGoal>> getAll(Authentication auth) {
        String role = getRoleName(auth);

        // Admin and analyst see all goals
        if ("SUPER_ADMIN".equals(role) || "ANALYST".equals(role) || "ADMIN".equals(role)) {
            return ResponseEntity.ok(sipGoalService.getAll());
        }

        // Investor sees only their own goals
        if ("INVESTOR".equals(role)) {
            return ResponseEntity.ok(
                    sipGoalService.getByAccount(getAccountId(auth)));
        }

        // Moderator, support agent — no goal access
        throw new BusinessRuleException(
                "Access denied. Your role cannot access goal data.");
    }

    // ── GET BY ID — ownership check ───────────────────────────────────────────
    @Operation(summary = "Get a single goal by ID",
               description = "INVESTOR: own goals only. ADMIN: any goal.")
    @GetMapping("/api/goals/{goalId}")
    public ResponseEntity<SipGoal> getById(
            @PathVariable UUID goalId,
            Authentication auth) {
        SipGoal goal = sipGoalService.getById(goalId);
        verifySipOwnership(goal.getSipId(), auth);
        return ResponseEntity.ok(goal);
    }

    // ── UPDATE — own goal only ────────────────────────────────────────────────
    @Operation(summary = "Update a goal",
               description = "INVESTOR: own goals only. ADMIN: any goal.")
    @PutMapping("/api/goals/{goalId}")
    public ResponseEntity<SipGoal> update(
            @PathVariable UUID goalId,
            @RequestBody @Valid UpdateSipGoalDTO dto,
            Authentication auth) {
        SipGoal goal = sipGoalService.getById(goalId);
        verifySipOwnership(goal.getSipId(), auth);
        return ResponseEntity.ok(sipGoalService.updateGoal(goalId, dto));
    }

    // ── DELETE — own goal only ────────────────────────────────────────────────
    @Operation(summary = "Delete a goal",
               description = "INVESTOR: own goals only. ADMIN: any goal.")
    @DeleteMapping("/api/goals/{goalId}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID goalId,
            Authentication auth) {
        SipGoal goal = sipGoalService.getById(goalId);
        verifySipOwnership(goal.getSipId(), auth);
        sipGoalService.deleteGoal(goalId);
        return ResponseEntity.noContent().build();
    }

    // ── PROGRESS — own goal only ──────────────────────────────────────────────
    @Operation(summary = "Goal progress with live NAV value",
               description = "INVESTOR: own goals only. ADMIN: any goal.")
    @GetMapping("/api/goals/{goalId}/progress")
    public ResponseEntity<GoalProgressDTO> getProgress(
            @PathVariable UUID goalId,
            Authentication auth) {
        SipGoal goal = sipGoalService.getById(goalId);
        verifySipOwnership(goal.getSipId(), auth);
        return ResponseEntity.ok(sipGoalService.getProgress(goalId));
    }

    // ── PROJECTION — own goal only ────────────────────────────────────────────
    @Operation(summary = "Goal projection — will you reach it?",
               description = "INVESTOR: own goals only. ADMIN: any goal.")
    @GetMapping("/api/goals/{goalId}/projection")
    public ResponseEntity<GoalProjectionDTO> getProjection(
            @PathVariable UUID goalId,
            Authentication auth) {
        SipGoal goal = sipGoalService.getById(goalId);
        verifySipOwnership(goal.getSipId(), auth);
        return ResponseEntity.ok(sipGoalService.getProjection(goalId));
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void verifySipOwnership(UUID sipId, Authentication auth) {
        String role = getRoleName(auth);

        // Admin and analyst can access any goal
        if ("SUPER_ADMIN".equals(role) || "ANALYST".equals(role) || "ADMIN".equals(role)) return;

        // Investor can only access their own goals
        if ("INVESTOR".equals(role)) {
            Sip sip = sipService.getById(sipId);
            if (!sip.getAccountId().equals(getAccountId(auth))) {
                throw new BusinessRuleException(
                        "Access denied. This goal belongs to a SIP that is not yours.");
            }
            return;
        }

        // Moderator, support agent — no goal access
        throw new BusinessRuleException(
                "Access denied. Your role cannot access goal data.");
    }
}
