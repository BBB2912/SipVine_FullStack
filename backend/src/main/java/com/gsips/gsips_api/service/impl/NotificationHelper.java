package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.entity.NotificationType;
import com.gsips.gsips_api.repository.NotificationTypeRepository;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.logging.Logger;

/**
 * Central helper to push notifications from any service.
 *
 * Usage:
 *   notifHelper.push("TICKET_RESOLVED", investorAccountId,
 *                    "Your ticket has been resolved",
 *                    "Your issue has been resolved. Please check.",
 *                    "TICKET", ticketId);
 *
 * All notification triggers live here — not scattered across services.
 *
 * Notification codes (must exist in notification_types table):
 *   SIP_INSTALMENT_RECORDED   → investor records instalment
 *   GOAL_ACHIEVED             → profit >= targetAmount
 *   GOAL_ON_TRACK             → trackStatus = on_track
 *   GOAL_BEHIND               → trackStatus = behind
 *   TICKET_CREATED            → investor raises ticket
 *   TICKET_ASSIGNED           → agent assigned to ticket
 *   TICKET_MESSAGE_RECEIVED   → new message on ticket thread
 *   TICKET_AWAITING_REPLY     → status changed to awaiting_user
 *   TICKET_RESOLVED           → status changed to resolved
 *   TICKET_CLOSED             → status changed to closed
 *   POST_LIKED                → someone liked the post
 *   POST_COMMENTED            → someone commented on post
 *   POST_FLAGGED              → moderator flagged the post
 *   NAV_UPDATED               → nightly NAV update completed
 *   ACCOUNT_SUSPENDED         → admin suspended account
 *   ACCOUNT_ACTIVATED         → admin reactivated account
 *   SYSTEM                    → general system messages
 */
@Component
public class NotificationHelper {

    private static final Logger log =
            Logger.getLogger(NotificationHelper.class.getName());

    @Autowired private NotificationService       notifService;
    @Autowired private NotificationTypeRepository typeRepo;

    /**
     * Push a notification to a specific investor.
     *
     * @param code      notification type code (must exist in notification_types)
     * @param accountId recipient's account UUID
     * @param title     short title shown in notification bell
     * @param body      longer description (nullable)
     * @param linkKey   frontend route hint e.g. "TICKET", "SIP", "GOAL"
     * @param entityId  UUID of the related entity (nullable)
     */
    public void push(String code, UUID accountId,
                     String title, String body,
                     String linkKey, UUID entityId) {
        try {
            NotificationType type = typeRepo.findByCode(code).orElse(null);
            if (type == null) {
                log.warning("Notification type not found: " + code +
                            " — seed notification_types table.");
                return;
            }
            CreateNotificationDTO dto = new CreateNotificationDTO();
            dto.setAccountId(accountId);
            dto.setTypeId(type.getId());
            dto.setTitle(title);
            dto.setBody(body);
            dto.setLinkKey(linkKey);
            dto.setEntityId(entityId);
            notifService.create(dto);
        } catch (Exception e) {
            // Notification failure must NEVER break the main action
            log.warning("Failed to push notification [" + code +
                        "] to " + accountId + ": " + e.getMessage());
        }
    }

    /** Convenience — push without body */
    public void push(String code, UUID accountId,
                     String title, String linkKey, UUID entityId) {
        push(code, accountId, title, null, linkKey, entityId);
    }
}
