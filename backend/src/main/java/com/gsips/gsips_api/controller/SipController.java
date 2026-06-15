package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.CreateSipDTO;
import com.gsips.gsips_api.dto.UpdateSipDTO;
import com.gsips.gsips_api.dto.UpdateSipStatusDTO;
import com.gsips.gsips_api.entity.Sip;
import com.gsips.gsips_api.exception.BusinessRuleException;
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

@Tag(name = "SIPs",
     description = "SIP management — investor sees own SIPs, admin sees all")
@RestController
@RequestMapping("/api/sips")
public class SipController extends BaseController {

    @Autowired private SipService sipService;

    // ── CREATE — accountId from JWT ───────────────────────────────────────────
    @Operation(summary = "Create a new SIP",
               description = "INVESTOR only. AccountId extracted from JWT automatically.")
    @PostMapping
    public ResponseEntity<Sip> create(
            @RequestBody @Valid CreateSipDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"INVESTOR".equals(role) && !"SUPER_ADMIN".equals(role)) {
            throw new BusinessRuleException(
                    "Only investors can create SIPs.");
        }
        dto.setAccountId(getAccountId(auth));
        return ResponseEntity.status(201).body(sipService.create(dto));
    }

    // ── GET ALL — role based ──────────────────────────────────────────────────
    @Operation(summary = "Get SIPs",
               description = "INVESTOR: your own SIPs only.\n" +
                             "ADMIN/ANALYST: all SIPs on the platform.\n" +
                             "Filter: ?status=active|paused|cancelled|completed")
    @GetMapping
    public ResponseEntity<List<Sip>> getAll(
            @RequestParam(required = false) String status,
            Authentication auth) {
        String role = getRoleName(auth);

        // Investor sees only their own SIPs
        if ("INVESTOR".equals(role)) {
            List<Sip> mine = sipService.getByAccount(getAccountId(auth));
            if (status != null && !status.isBlank()) {
                mine = mine.stream()
                        .filter(s -> status.equals(s.getStatus()))
                        .toList();
            }
            return ResponseEntity.ok(mine);
        }

        // Admin / Analyst sees all SIPs
        if ("SUPER_ADMIN".equals(role) || "ANALYST".equals(role) || "ADMIN".equals(role)) {
            if (status != null && !status.isBlank())
                return ResponseEntity.ok(sipService.getByStatus(status));
            return ResponseEntity.ok(sipService.getAll());
        }

        // Moderator, support agent — no SIP access
        throw new BusinessRuleException(
                "Access denied. Your role cannot access SIP data.");
    }

    // ── UPDATE — investor edits own SIP ──────────────────────────────────────
    @Operation(
        summary = "Update SIP — investor only",
        description = "INVESTOR: own SIPs only. Cannot update cancelled or completed SIPs.\n" +
                      "Updatable fields: monthlyAmount, sipDay, durationMonths, stepUpPct.\n" +
                      "Only include fields you want to change — others stay unchanged."
    )
    @PutMapping("/{id}")
    public ResponseEntity<Sip> update(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateSipDTO dto,
            Authentication auth) {
        // Only investor can update their own SIP
        // Admin cannot update investor's personal SIP data
        String role = getRoleName(auth);
        if (!"INVESTOR".equals(role))
            throw new BusinessRuleException(
                    "Only investors can update their SIPs.");
        Sip sip = sipService.getById(id);
        if (!sip.getAccountId().equals(getAccountId(auth)))
            throw new BusinessRuleException(
                    "Access denied. This SIP does not belong to your account.");
        return ResponseEntity.ok(sipService.update(id, dto));
    }

    // ── GET BY ID — ownership check ───────────────────────────────────────────
    @Operation(summary = "Get a SIP by ID",
               description = "INVESTOR: own SIPs only. ADMIN: any SIP.")
    @GetMapping("/{id}")
    public ResponseEntity<Sip> getById(
            @PathVariable UUID id,
            Authentication auth) {
        Sip sip = sipService.getById(id);
        enforceOwnership(sip, auth);
        return ResponseEntity.ok(sip);
    }

    // ── STATUS TRANSITIONS — ownership check ──────────────────────────────────
    @Operation(summary = "Update SIP status — paused, active, cancelled, completed")
    @PutMapping("/{id}/status")
    public ResponseEntity<Sip> updateStatus(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateSipStatusDTO dto,
            Authentication auth) {
        enforceOwnership(sipService.getById(id), auth);
        return ResponseEntity.ok(sipService.updateSipStatus(id, dto));
    }

    @Operation(summary = "Pause an active SIP")
    @PutMapping("/{id}/pause")
    public ResponseEntity<Sip> pause(
            @PathVariable UUID id, Authentication auth) {
        enforceOwnership(sipService.getById(id), auth);
        return ResponseEntity.ok(sipService.pause(id));
    }

    @Operation(summary = "Resume a paused SIP")
    @PutMapping("/{id}/resume")
    public ResponseEntity<Sip> resume(
            @PathVariable UUID id, Authentication auth) {
        enforceOwnership(sipService.getById(id), auth);
        return ResponseEntity.ok(sipService.resume(id));
    }

    @Operation(summary = "Cancel a SIP")
    @PutMapping("/{id}/cancel")
    public ResponseEntity<Sip> cancel(
            @PathVariable UUID id, Authentication auth) {
        enforceOwnership(sipService.getById(id), auth);
        return ResponseEntity.ok(sipService.cancel(id));
    }

    @Operation(summary = "Mark SIP as completed")
    @PutMapping("/{id}/complete")
    public ResponseEntity<Sip> complete(
            @PathVariable UUID id, Authentication auth) {
        enforceOwnership(sipService.getById(id), auth);
        return ResponseEntity.ok(sipService.complete(id));
    }

    @Operation(summary = "Soft delete a SIP")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id, Authentication auth) {
        enforceOwnership(sipService.getById(id), auth);
        sipService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void enforceOwnership(Sip sip, Authentication auth) {
        String role = getRoleName(auth);
        if ("SUPER_ADMIN".equals(role) || "ADMIN".equals(role)) return;
        if ("INVESTOR".equals(role)) {
            if (!sip.getAccountId().equals(getAccountId(auth)))
                throw new BusinessRuleException(
                        "Access denied. This SIP does not belong to your account.");
            return;
        }
        throw new BusinessRuleException(
                "Access denied. Your role cannot manage SIPs.");
    }
}
