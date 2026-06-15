package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Fund;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.impl.SipScheduler;
import com.gsips.gsips_api.service.interfaces.FundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Funds",
     description = "Mutual fund catalogue — all users can read, admin manages")
@RestController
@RequestMapping("/api/funds")
public class FundController extends BaseController {

    @Autowired private FundService  fundService;
    @Autowired private SipScheduler sipScheduler;

    // ── CREATE — admin only ───────────────────────────────────────────────────
    @Operation(summary = "Create a fund — admin only")
    @PostMapping
    public ResponseEntity<Fund> create(
            @RequestBody @Valid CreateFundDTO dto,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.status(201).body(fundService.create(dto));
    }

    // ── READ — all authenticated ──────────────────────────────────────────────
    @Operation(summary = "Get all funds")
    @GetMapping
    public ResponseEntity<List<Fund>> getAll() {
        return ResponseEntity.ok(fundService.getAll());
    }

    @Operation(summary = "Get active funds only")
    @GetMapping("/active")
    public ResponseEntity<List<Fund>> getAllActive() {
        return ResponseEntity.ok(fundService.getAllActive());
    }

    @Operation(summary = "Search funds by name")
    @GetMapping("/search")
    public ResponseEntity<List<Fund>> search(
            @RequestParam("q") String keyword) {
        return ResponseEntity.ok(fundService.search(keyword));
    }

    @Operation(summary = "Get fund by ID")
    @GetMapping("/{id}")
    public ResponseEntity<Fund> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(fundService.getById(id));
    }

    @Operation(summary = "Get fund by AMFI scheme code")
    @GetMapping("/code/{code}")
    public ResponseEntity<Fund> getByAmfiCode(@PathVariable String code) {
        return ResponseEntity.ok(fundService.getByAmfiCode(code));
    }

    // ── UPDATE — admin only ───────────────────────────────────────────────────
    @Operation(summary = "Update NAV manually — admin only")
    @PutMapping("/{id}/nav")
    public ResponseEntity<Fund> updateNav(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateNavDTO dto,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.ok(fundService.updateNav(id, dto));
    }

    @Operation(summary = "Enable or disable fund — admin only")
    @PutMapping("/{id}/active")
    public ResponseEntity<Fund> setActive(
            @PathVariable UUID id,
            @RequestBody @Valid SetActiveDTO dto,
            Authentication auth) {
        enforceAdmin(auth);
        return ResponseEntity.ok(fundService.setActive(id, dto));
    }

    // ── NAV SCHEDULER — admin only ────────────────────────────────────────────

    @Operation(
        summary = "Manually trigger NAV update — admin only",
        description = "Triggers the same logic as the nightly 11 PM scheduler. " +
                      "Downloads NAVAll.txt from portal.amfiindia.com and updates " +
                      "all active funds in the catalogue. Use this for testing " +
                      "without waiting for 11 PM."
    )
    @PostMapping("/trigger-nav-update")
    public ResponseEntity<Map<String, Object>> triggerNavUpdate(
            Authentication auth) {
        enforceAdmin(auth);

        log.info("Manual NAV update triggered by admin: " + getAccountId(auth));
        sipScheduler.updateAllFundNavs();

        return ResponseEntity.ok(Map.of(
            "message", "NAV update triggered. Check console for details.",
            "time", LocalDateTime.now().toString(),
            "source", "portal.amfiindia.com/spages/NAVAll.txt"
        ));
    }

    @Operation(
        summary = "Get funds with failed NAV fetch — admin only",
        description = "Returns funds where the last nightly NAV update failed. " +
                      "Admin can use this to identify stale NAV data."
    )
//    @GetMapping("/nav-failed")
//    public ResponseEntity<List<Fund>> getNavFailed(Authentication auth) {
//        enforceAdmin(auth);
//        return ResponseEntity.ok(fundService.getNavFailed());
//    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void enforceAdmin(Authentication auth) {
        if (!"SUPER_ADMIN".equals(getRoleName(auth)) && !"ADMIN".equals(getRoleName(auth)))
            throw new BusinessRuleException("Only admins can manage funds.");
    }

    private static final java.util.logging.Logger log =
            java.util.logging.Logger.getLogger(FundController.class.getName());
}
