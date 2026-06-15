package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.PortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Portfolio",
     description = "Portfolio dashboard — investor sees own, admin/analyst pass ?accountId=")
@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController extends BaseController {

    @Autowired private PortfolioService portfolioService;

    // ── SUMMARY ───────────────────────────────────────────────────────────────
    @Operation(
        summary = "Portfolio summary",
        description = "INVESTOR: returns your own portfolio. No params needed.\n" +
                      "SUPER_ADMIN/ANALYST: pass ?accountId=<investor-uuid> to view any investor.\n" +
                      "Returns: total invested, current value, return %, SIP counts."
    )
    @GetMapping("/summary")
    public ResponseEntity<PortfolioSummaryDTO> getSummary(
            @RequestParam(required = false) UUID accountId,
            Authentication auth) {
        return ResponseEntity.ok(
                portfolioService.getSummary(resolve(accountId, auth)));
    }

    // ── ALLOCATION ────────────────────────────────────────────────────────────
    @Operation(
        summary = "Portfolio allocation by fund type",
        description = "INVESTOR: your own allocation.\n" +
                      "SUPER_ADMIN/ANALYST: pass ?accountId= to view any investor."
    )
    @GetMapping("/allocation")
    public ResponseEntity<PortfolioAllocationDTO> getAllocation(
            @RequestParam(required = false) UUID accountId,
            Authentication auth) {
        return ResponseEntity.ok(
                portfolioService.getAllocation(resolve(accountId, auth)));
    }

    // ── PERFORMANCE ───────────────────────────────────────────────────────────
    @Operation(
        summary = "Portfolio performance",
        description = "INVESTOR: your own performance with live NAV.\n" +
                      "SUPER_ADMIN/ANALYST: pass ?accountId= to view any investor."
    )
    @GetMapping("/performance")
    public ResponseEntity<PortfolioPerformanceDTO> getPerformance(
            @RequestParam(required = false) UUID accountId,
            Authentication auth) {
        return ResponseEntity.ok(
                portfolioService.getPerformance(resolve(accountId, auth)));
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    /**
     * Resolves which accountId to use:
     *
     * INVESTOR      → always own accountId from JWT (ignore any param)
     * SUPER_ADMIN   → requires ?accountId= (admin has no portfolio)
     * ANALYST       → requires ?accountId= (analyst has no portfolio)
     * MODERATOR     → blocked — no portfolio access
     * SUPPORT_AGENT → blocked — no portfolio access
     */
    private UUID resolve(UUID paramAccountId, Authentication auth) {
        String role = getRoleName(auth);

        switch (role) {
            case "INVESTOR":
                // Always use JWT accountId — ignore any param
                return getAccountId(auth);

            case "SUPER_ADMIN":
            case "ADMIN":
            case "ANALYST":
                if (paramAccountId == null) {
                    throw new BusinessRuleException(
                        "Please provide ?accountId=<investor-uuid> to view " +
                        "an investor's portfolio. " +
                        "Admin and Analyst accounts do not have their own portfolio.");
                }
                return paramAccountId;

            default:
                throw new BusinessRuleException(
                    "Access denied. Role " + role +
                    " does not have access to portfolio data.");
        }
    }
}
