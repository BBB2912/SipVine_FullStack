package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.CreateTicketMessageDTO;
import com.gsips.gsips_api.entity.Ticket;
import com.gsips.gsips_api.entity.TicketMessage;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.TicketMessageService;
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

@Tag(name = "Ticket Messages",
     description = "Messages within a ticket thread — investor and assigned agent only")
@RestController
@RequestMapping("/api/tickets")
public class TicketMessageController extends BaseController {

    @Autowired private TicketMessageService messageService;
    @Autowired private TicketService ticketService;

    // POST /api/tickets/{ticketId}/messages
    @Operation(
        summary = "Send a message on a ticket",
        description = "Investor can message on their own tickets. " +
                      "Support agent and admin can message on any ticket. " +
                      "senderId is set from JWT automatically."
    )
    @PostMapping("/{ticketId}/messages")
    public ResponseEntity<TicketMessage> addMessage(
            @PathVariable UUID ticketId,
            @RequestBody @Valid CreateTicketMessageDTO dto,
            Authentication auth) {
        verifyTicketAccess(ticketId, auth);
        // Set senderId from JWT — client cannot fake who is sending
        dto.setSenderId(getAccountId(auth));
        dto.setSenderType(resolveSenderType(auth));
        return ResponseEntity.status(201).body(messageService.addMessage(ticketId, dto));
    }

    // GET /api/tickets/{ticketId}/messages — admin/agent sees all including internal
    @Operation(
        summary = "Get all messages on a ticket — admin/agent",
        description = "Returns all messages including internal admin notes."
    )
    @GetMapping("/{ticketId}/messages")
    public ResponseEntity<List<TicketMessage>> getAll(
            @PathVariable UUID ticketId,
            Authentication auth) {
        verifyTicketAccess(ticketId, auth);
        return ResponseEntity.ok(messageService.getAllByTicket(ticketId));
    }

    // GET /api/tickets/{ticketId}/messages/user — investor sees only non-internal
    @Operation(
        summary = "Get user-visible messages on a ticket",
        description = "Returns messages visible to the investor — excludes internal admin notes."
    )
    @GetMapping("/{ticketId}/messages/user")
    public ResponseEntity<List<TicketMessage>> getUserVisible(
            @PathVariable UUID ticketId,
            Authentication auth) {
        verifyTicketAccess(ticketId, auth);
        return ResponseEntity.ok(messageService.getUserVisibleByTicket(ticketId));
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────
    /**
     * Ticket access rules:
     * INVESTOR      — can access only their own tickets
     * SUPPORT_AGENT — can access any ticket (assigned or not)
     * SUPER_ADMIN   — can access any ticket
     * Others        — denied
     */
    private void verifyTicketAccess(UUID ticketId, Authentication auth) {
        String role = getRoleName(auth);

        // Admin and support can access any ticket
        if ("SUPER_ADMIN".equals(role) || "SUPPORT_AGENT".equals(role) || "ADMIN".equals(role)) return;

        // Investor can only access their own ticket
        if ("INVESTOR".equals(role)) {
            Ticket ticket = ticketService.getById(ticketId);
            if (!ticket.getAccountId().equals(getAccountId(auth))) {
                throw new BusinessRuleException(
                        "Access denied. This ticket does not belong to your account.");
            }
            return;
        }

        throw new BusinessRuleException("Access denied for role: " + role);
    }

    private String resolveSenderType(Authentication auth) {
        String role = getRoleName(auth);
        return switch (role) {
            case "INVESTOR"      -> "user";
            case "SUPPORT_AGENT" -> "admin";
            case "SUPER_ADMIN"   -> "admin";
            default              -> "user";
        };
    }
}
