package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.InstalmentReceiptDTO;
import com.gsips.gsips_api.dto.RecordInstalmentDTO;
import com.gsips.gsips_api.entity.Sip;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.SipNavLogService;
import com.gsips.gsips_api.service.interfaces.SipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "SIP Instalments",
     description = "Monthly instalments — NAV auto-fetched, dynamic goal splits")
@RestController
@RequestMapping("/api/sips")
public class SipNavLogController extends BaseController {

    @Autowired private SipNavLogService navLogService;
    @Autowired private SipService       sipService;

    // ── RECORD — own SIP only ─────────────────────────────────────────────────
    @Operation(summary = "Record monthly instalment",
               description = "Minimum body: { \"instalmentDate\": \"2026-05-31\" }\n" +
                             "NAV fetched from AMFI automatically for catalogue funds.\n" +
                             "INVESTOR: own SIPs only. ADMIN: any SIP.")
    @PostMapping("/{sipId}/instalments")
    public ResponseEntity<InstalmentReceiptDTO> record(
            @PathVariable UUID sipId,
            @RequestBody @Valid RecordInstalmentDTO dto,
            Authentication auth) {
        verifyOwnership(sipId, auth);
        return ResponseEntity.status(201)
                .body(navLogService.recordInstalment(sipId, dto));
    }

    // ── GET ALL RECEIPTS — dynamic goal splits ────────────────────────────────
    @Operation(summary = "Get instalment history with dynamic goal splits",
               description = "Goal splits calculated from CURRENT goals — updates retroactively.")
    @GetMapping("/{sipId}/instalments")
    public ResponseEntity<List<InstalmentReceiptDTO>> getBySip(
            @PathVariable UUID sipId,
            Authentication auth) {
        verifyOwnership(sipId, auth);
        return ResponseEntity.ok(navLogService.getReceiptsBySip(sipId));
    }

    // ── GET SINGLE RECEIPT ────────────────────────────────────────────────────
    @Operation(summary = "Get single instalment receipt with dynamic goal splits")
    @GetMapping("/{sipId}/instalments/{instalmentId}")
    public ResponseEntity<InstalmentReceiptDTO> getOne(
            @PathVariable UUID sipId,
            @PathVariable long instalmentId,
            Authentication auth) {
        verifyOwnership(sipId, auth);
        return ResponseEntity.ok(navLogService.getReceipt(instalmentId));
    }

    // ── SUMMARY ───────────────────────────────────────────────────────────────
    @Operation(summary = "Get instalment summary — total units and total invested")
    @GetMapping("/{sipId}/instalments/summary")
    public ResponseEntity<Map<String, BigDecimal>> getSummary(
            @PathVariable UUID sipId,
            Authentication auth) {
        verifyOwnership(sipId, auth);
        return ResponseEntity.ok(Map.of(
                "totalUnits",  navLogService.sumTotalUnits(sipId),
                "totalAmount", navLogService.sumTotalAmount(sipId)
        ));
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void verifyOwnership(UUID sipId, Authentication auth) {
        String role = getRoleName(auth);
        if ("SUPER_ADMIN".equals(role) || "ADMIN".equals(role)) return;
        if ("INVESTOR".equals(role)) {
            Sip sip = sipService.getById(sipId);
            if (!sip.getAccountId().equals(getAccountId(auth)))
                throw new BusinessRuleException(
                        "Access denied. This SIP does not belong to your account.");
            return;
        }
        throw new BusinessRuleException(
                "Access denied. Your role cannot access SIP instalments.");
    }
}
