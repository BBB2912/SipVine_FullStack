package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.entity.Notification;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.repository.NotificationRepository;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Notifications",
     description = "Notifications — investor sees own, admin sees all")
@RestController
@RequestMapping("/api/notifications")
public class NotificationController extends BaseController {

    @Autowired private NotificationService    notifService;
    @Autowired private NotificationRepository notifRepo;

    // ── GET ALL — role based ──────────────────────────────────────────────────
    @Operation(summary = "Get notifications",
               description = "INVESTOR: your own notifications.\n" +
                             "ADMIN: all notifications (platform monitoring).\n" +
                             "Other roles: own notifications.")
    @GetMapping
    public ResponseEntity<List<Notification>> getAll(Authentication auth) {
        String role = getRoleName(auth);
        if ("SUPER_ADMIN".equals(role))
            return ResponseEntity.ok(notifService.getAll());
        return ResponseEntity.ok(
                notifService.getByAccount(getAccountId(auth)));
    }

    // ── UNREAD ────────────────────────────────────────────────────────────────
    @Operation(summary = "Get my unread notifications")
    @GetMapping("/unread")
    public ResponseEntity<List<Notification>> getUnread(Authentication auth) {
        return ResponseEntity.ok(notifService.getUnread(getAccountId(auth)));
    }

    // ── COUNT ─────────────────────────────────────────────────────────────────
    @Operation(summary = "Get unread count — for notification badge")
    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getCount(Authentication auth) {
        return ResponseEntity.ok(
                Map.of("unread", notifService.countUnread(getAccountId(auth))));
    }

    // ── MARK ONE READ — own only ──────────────────────────────────────────────
    @Operation(summary = "Mark a notification as read")
    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markRead(
            @PathVariable long id, Authentication auth) {
        enforceOwnership(id, auth);
        notifService.markRead(id);
        return ResponseEntity.noContent().build();
    }

    // ── MARK ALL READ ─────────────────────────────────────────────────────────
    @Operation(summary = "Mark all my notifications as read")
    @PutMapping("/read-all")
    public ResponseEntity<Void> markAllRead(Authentication auth) {
        notifService.markAllRead(getAccountId(auth));
        return ResponseEntity.noContent().build();
    }

    // ── DELETE — own only ─────────────────────────────────────────────────────
    @Operation(summary = "Delete a notification")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable long id, Authentication auth) {
        enforceOwnership(id, auth);
        notifService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── HELPER ────────────────────────────────────────────────────────────────
    private void enforceOwnership(long notifId, Authentication auth) {
        if ("SUPER_ADMIN".equals(getRoleName(auth))) return;
        Notification notif = notifRepo.findById(notifId)
                .orElseThrow(() -> new BusinessRuleException(
                        "Notification not found: " + notifId));
        if (!notif.getAccountId().equals(getAccountId(auth)))
            throw new BusinessRuleException(
                    "Access denied. This notification does not belong to your account.");
    }
}
