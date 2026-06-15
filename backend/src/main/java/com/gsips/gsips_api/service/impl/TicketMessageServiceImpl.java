package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.CreateTicketMessageDTO;
import com.gsips.gsips_api.entity.TicketMessage;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.TicketMessageRepository;
import com.gsips.gsips_api.repository.TicketRepository;
import com.gsips.gsips_api.service.interfaces.TicketMessageService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import com.gsips.gsips_api.entity.Ticket;
import com.gsips.gsips_api.service.impl.NotificationHelper;
import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.repository.NotificationTypeRepository;
import com.gsips.gsips_api.service.interfaces.NotificationService;

@Service
public class TicketMessageServiceImpl implements TicketMessageService {
    @Autowired private NotificationHelper notifHelper;
    @Autowired private NotificationService      notificationService;
    @Autowired private NotificationTypeRepository notifTypeRepo;


    @Autowired private TicketMessageRepository messageRepo;
    @Autowired private TicketRepository ticketRepo;

    @Override
    @Transactional
    public TicketMessage addMessage(UUID ticketId, CreateTicketMessageDTO dto) {
        ticketRepo.findByIdAndDeletedAtIsNull(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        TicketMessage m = new TicketMessage();
        m.setTicketId(ticketId);
        m.setSenderType(dto.getSenderType());
        m.setSenderId(dto.getSenderId());
        m.setMessage(dto.getMessage());
        m.setInternal(dto.isInternal());
        TicketMessage saved = messageRepo.save(m);
        // Notify the OTHER party (not the sender)
        try {
            com.gsips.gsips_api.entity.Ticket ticket =
                ticketRepo.findByIdAndDeletedAtIsNull(ticketId).orElse(null);
            if (ticket != null && !dto.isInternal()) {
                boolean senderIsInvestor = "investor".equalsIgnoreCase(dto.getSenderType());
                if (!senderIsInvestor && ticket.getAssignedTo() == null) {
                    // agent replied — notify investor
                    notifHelper.push("TICKET_MESSAGE_RECEIVED",
                          ticket.getAccountId(),
                          "New Message on Your Ticket",
                          "The support team has replied to your ticket.",
                          "TICKET", ticketId);
                } else if (senderIsInvestor && ticket.getAssignedTo() != null) {
                    // investor replied — notify assigned agent
                    notifHelper.push("TICKET_MESSAGE_RECEIVED",
                          ticket.getAssignedTo(),
                          "Investor Replied to Ticket",
                          "The investor has responded to the ticket.",
                          "TICKET", ticketId);
                }
            }
        } catch (Exception ignored) {}
        return saved;
    }

    @Override public List<TicketMessage> getAllByTicket(UUID ticketId)         { return messageRepo.findByTicketIdOrderByCreatedAtAsc(ticketId); }
    @Override public List<TicketMessage> getUserVisibleByTicket(UUID ticketId) { return messageRepo.findByTicketIdAndIsInternalFalseOrderByCreatedAtAsc(ticketId); }

    // ── NOTIFICATION HELPER ───────────────────────────────────────────────────
    private void notify(UUID accountId, String typeCode,
                        String title, String body,
                        String linkKey, UUID entityId) {
        try {
            notifTypeRepo.findByCode(typeCode).ifPresent(type -> {
                CreateNotificationDTO nd = new CreateNotificationDTO();
                nd.setAccountId(accountId);
                nd.setTypeId(type.getId());
                nd.setTitle(title);
                nd.setBody(body);
                nd.setLinkKey(linkKey);
                nd.setEntityId(entityId);
                notificationService.create(nd);
            });
        } catch (Exception ex) {}
    }

}
