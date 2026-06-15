package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Ticket;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Tickets",
     description = "Support tickets — investor sees own, support/admin see all")
@RestController
@RequestMapping("/api/tickets")
public class TicketController extends BaseController {

    @Autowired private TicketService ticketService;

    // ── CREATE — accountId from JWT ───────────────────────────────────────────
    @Operation(summary = "Raise a support ticket",
               description = "INVESTOR only. AccountId extracted from JWT automatically.")
    @PostMapping
    public ResponseEntity<Ticket> create(
            @RequestBody @Valid CreateTicketDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"INVESTOR".equals(role) && !"SUPER_ADMIN".equals(role)) {
            throw new BusinessRuleException(
                    "Only investors can raise support tickets.");
        }
        dto.setAccountId(getAccountId(auth));
        return ResponseEntity.status(201).body(ticketService.create(dto));
    }

    // ── GET ALL — role based ──────────────────────────────────────────────────
    @Operation(summary = "Get tickets",
               description = "INVESTOR: your own tickets only.\n" +
                             "SUPPORT_AGENT: all tickets.\n" +
                             "ANALYST: all tickets read-only.\n" +
                             "ADMIN: all tickets.\n" +
                             "Filter: ?status=open|in_progress|awaiting_user|resolved|closed")
    @GetMapping
    public ResponseEntity<List<Ticket>> getAll(
            @RequestParam(required = false) String status,
            Authentication auth) {
        String role = getRoleName(auth);

        // Investor sees only own tickets
        if ("INVESTOR".equals(role)) {
            List<Ticket> mine = ticketService.getByAccount(getAccountId(auth));
            if (status != null && !status.isBlank()) {
                mine = mine.stream()
                        .filter(t -> status.equals(t.getStatus()))
                        .toList();
            }
            return ResponseEntity.ok(mine);
        }

        // Support, Analyst, Admin see all tickets
        if ("SUPPORT_AGENT".equals(role) || "ANALYST".equals(role)
                || "SUPER_ADMIN".equals(role) || "ADMIN".equals(role)) {
            if (status != null && !status.isBlank())
                return ResponseEntity.ok(ticketService.getByStatus(status));
            return ResponseEntity.ok(ticketService.getAll());
        }

        // Moderator — no ticket access
        throw new BusinessRuleException(
                "Access denied. Moderators cannot access support tickets.");
    }

    // ── GET BY ID — ownership check ───────────────────────────────────────────
    @Operation(summary = "Get a ticket by ID",
               description = "INVESTOR: own tickets only. SUPPORT/ADMIN: any ticket.")
    @GetMapping("/{id}")
    public ResponseEntity<Ticket> getById(
            @PathVariable UUID id,
            Authentication auth) {
        Ticket ticket = ticketService.getById(id);
        enforceTicketAccess(ticket, auth);
        return ResponseEntity.ok(ticket);
    }

    // ── AGENT ASSIGNED ────────────────────────────────────────────────────────
    @Operation(summary = "Tickets assigned to me — support agent")
    @GetMapping("/agent/mine")
    public ResponseEntity<List<Ticket>> getMyAssigned(Authentication auth) {
        String role = getRoleName(auth);
        if (!"SUPPORT_AGENT".equals(role) && !"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role))
            throw new BusinessRuleException(
                    "Only support agents can view assigned tickets.");
        return ResponseEntity.ok(
                ticketService.getByAssignedTo(getAccountId(auth)));
    }

    // ── UPDATE STATUS — support/admin only ───────────────────────────────────
    @Operation(summary = "Update ticket status — support agent or admin")
    @PutMapping("/{id}/status")
    public ResponseEntity<Ticket> updateStatus(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateTicketStatusDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"SUPPORT_AGENT".equals(role) && !"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role))
            throw new BusinessRuleException(
                    "Only support agents and admins can update ticket status.");
        return ResponseEntity.ok(ticketService.updateStatus(id, dto));
    }

    // ── UPDATE PRIORITY — support/admin only ──────────────────────────────────
    @Operation(summary = "Update ticket priority — support agent or admin")
    @PutMapping("/{id}/priority")
    public ResponseEntity<Ticket> updatePriority(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateTicketPriorityDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"SUPPORT_AGENT".equals(role) && !"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role))
            throw new BusinessRuleException(
                    "Only support agents and admins can update ticket priority.");
        return ResponseEntity.ok(ticketService.updatePriority(id, dto));
    }

    // ── ASSIGN — admin only ───────────────────────────────────────────────────
    @Operation(summary = "Assign ticket to support agent — admin only")
    @PutMapping("/{id}/assign")
    public ResponseEntity<Ticket> assign(
            @PathVariable UUID id,
            @RequestBody @Valid AssignTicketDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"SUPER_ADMIN".equals(role) && !"SUPPORT_AGENT".equals(role) && !"ADMIN".equals(role))
            throw new BusinessRuleException(
                    "Only admins and support agents can assign tickets.");
        return ResponseEntity.ok(ticketService.assign(id, dto));
    }

    // ── DELETE — admin only ───────────────────────────────────────────────────
    @Operation(summary = "Soft delete a ticket — admin only")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"SUPER_ADMIN".equals(role))
            throw new BusinessRuleException("Only admins can delete tickets.");
        ticketService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void enforceTicketAccess(Ticket ticket, Authentication auth) {
        String role = getRoleName(auth);
        if ("SUPER_ADMIN".equals(role) || "SUPPORT_AGENT".equals(role) || "ADMIN".equals(role)
                || "ANALYST".equals(role)) return;
        if ("INVESTOR".equals(role)) {
            if (!ticket.getAccountId().equals(getAccountId(auth)))
                throw new BusinessRuleException(
                        "Access denied. This ticket does not belong to your account.");
            return;
        }
        throw new BusinessRuleException("Access denied for role: " + role);
    }
}
