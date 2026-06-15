package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.CreateTicketAttachmentDTO;
import com.gsips.gsips_api.entity.Ticket;
import com.gsips.gsips_api.entity.TicketAttachment;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.TicketAttachmentService;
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

@Tag(name = "Ticket Attachments",
     description = "File attachments on tickets — own ticket or admin/agent")
@RestController
@RequestMapping("/api/tickets")
public class TicketAttachmentController extends BaseController {

    @Autowired private TicketAttachmentService attachmentService;
    @Autowired private TicketService ticketService;

    // POST /api/tickets/{ticketId}/attachments
    @Operation(
        summary = "Upload attachment to a ticket",
        description = "Investor can upload to their own tickets only. " +
                      "uploaderId set from JWT automatically."
    )
    @PostMapping("/{ticketId}/attachments")
    public ResponseEntity<TicketAttachment> upload(
            @PathVariable UUID ticketId,
            @RequestBody @Valid CreateTicketAttachmentDTO dto,
            Authentication auth) {
        verifyTicketAccess(ticketId, auth);
        dto.setUploaderId(getAccountId(auth)); // set from JWT — cannot be faked
        return ResponseEntity.status(201).body(attachmentService.upload(ticketId, dto));
    }

    // GET /api/tickets/{ticketId}/attachments
    @Operation(
        summary = "Get attachments for a ticket",
        description = "Investor can view attachments on their own tickets only."
    )
    @GetMapping("/{ticketId}/attachments")
    public ResponseEntity<List<TicketAttachment>> getByTicket(
            @PathVariable UUID ticketId,
            Authentication auth) {
        verifyTicketAccess(ticketId, auth);
        return ResponseEntity.ok(attachmentService.getByTicket(ticketId));
    }

    // GET /api/tickets/attachments/{id}
    @Operation(summary = "Get a single attachment by ID")
    @GetMapping("/attachments/{id}")
    public ResponseEntity<TicketAttachment> getById(
            @PathVariable UUID id,
            Authentication auth) {
        TicketAttachment attachment = attachmentService.getById(id);
        verifyTicketAccess(attachment.getTicketId(), auth);
        return ResponseEntity.ok(attachment);
    }

    // DELETE /api/tickets/attachments/{id}
    @Operation(
        summary = "Delete an attachment",
        description = "Investor can delete attachments they uploaded. " +
                      "Admin can delete any attachment."
    )
    @DeleteMapping("/attachments/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            Authentication auth) {
        TicketAttachment attachment = attachmentService.getById(id);
        String role = getRoleName(auth);

        // Admin can delete any attachment
        if ("SUPER_ADMIN".equals(role)) {
            attachmentService.delete(id);
            return ResponseEntity.noContent().build();
        }

        // Investor can only delete their own uploads
        if (!attachment.getUploaderId().equals(getAccountId(auth))) {
            throw new BusinessRuleException(
                    "Access denied. You can only delete attachments you uploaded.");
        }

        attachmentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void verifyTicketAccess(UUID ticketId, Authentication auth) {
        String role = getRoleName(auth);
        if ("SUPER_ADMIN".equals(role) || "SUPPORT_AGENT".equals(role) || "ADMIN".equals(role)) return;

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
}
