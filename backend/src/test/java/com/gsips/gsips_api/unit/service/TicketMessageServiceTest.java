package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateTicketMessageDTO;
import com.gsips.gsips_api.entity.Ticket;
import com.gsips.gsips_api.entity.TicketMessage;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.TicketMessageRepository;
import com.gsips.gsips_api.repository.TicketRepository;
import com.gsips.gsips_api.repository.NotificationTypeRepository;
import com.gsips.gsips_api.service.impl.NotificationHelper;
import com.gsips.gsips_api.service.impl.TicketMessageServiceImpl;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("TicketMessageService — Ticket Thread Messages")
class TicketMessageServiceTest {

    @Mock TicketMessageRepository messageRepo;
    @Mock TicketRepository ticketRepo;
    @Mock NotificationHelper notifHelper;
    @Mock NotificationService notificationService;
    @Mock NotificationTypeRepository notifTypeRepo;
    @InjectMocks TicketMessageServiceImpl messageService;

    private UUID ticketId, accountId, agentId, senderId;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        ticketId  = UUID.randomUUID();
        accountId = UUID.randomUUID();
        agentId   = UUID.randomUUID();
        senderId  = UUID.randomUUID();

        ticket = new Ticket();
        ticket.setId(ticketId);
        ticket.setAccountId(accountId);
        ticket.setStatus("open");
    }

    // ── ADD MESSAGE — TICKET NOT FOUND ────────────────────────────────────────
    @Test @DisplayName("addMessage — throws ResourceNotFoundException when ticket missing")
    void addMessage_ticketNotFound() {
        CreateTicketMessageDTO dto = new CreateTicketMessageDTO();
        dto.setSenderId(senderId);
        dto.setSenderType("user");
        dto.setMessage("Hello?");

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> messageService.addMessage(ticketId, dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── AGENT REPLIES TO UNASSIGNED TICKET → NOTIFY INVESTOR ─────────────────
    @Test @DisplayName("addMessage — agent reply on unassigned ticket notifies investor")
    void addMessage_agentReplyNotifiesInvestor() {
        ticket.setAssignedTo(null); // unassigned

        CreateTicketMessageDTO dto = new CreateTicketMessageDTO();
        dto.setSenderId(agentId);
        dto.setSenderType("admin");
        dto.setMessage("We are looking into this.");
        dto.setInternal(false);

        TicketMessage saved = new TicketMessage();
        saved.setId(1L);
        saved.setTicketId(ticketId);
        saved.setSenderType("admin");
        saved.setSenderId(agentId);
        saved.setMessage("We are looking into this.");

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(messageRepo.save(any())).thenReturn(saved);

        TicketMessage result = messageService.addMessage(ticketId, dto);

        assertThat(result.getMessage()).isEqualTo("We are looking into this.");
        verify(notifHelper).push(eq("TICKET_MESSAGE_RECEIVED"), eq(accountId),
                anyString(), anyString(), eq("TICKET"), eq(ticketId));
    }

    // ── INVESTOR REPLIES TO ASSIGNED TICKET → NOTIFY AGENT ───────────────────
    @Test @DisplayName("addMessage — investor reply on assigned ticket notifies agent")
    void addMessage_investorReplyNotifiesAgent() {
        ticket.setAssignedTo(agentId); // assigned

        CreateTicketMessageDTO dto = new CreateTicketMessageDTO();
        dto.setSenderId(accountId);
        dto.setSenderType("investor");
        dto.setMessage("Any update on this?");
        dto.setInternal(false);

        TicketMessage saved = new TicketMessage();
        saved.setId(2L);
        saved.setTicketId(ticketId);
        saved.setSenderType("investor");
        saved.setSenderId(accountId);
        saved.setMessage("Any update on this?");

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(messageRepo.save(any())).thenReturn(saved);

        TicketMessage result = messageService.addMessage(ticketId, dto);

        assertThat(result.getSenderType()).isEqualTo("investor");
        verify(notifHelper).push(eq("TICKET_MESSAGE_RECEIVED"), eq(agentId),
                anyString(), anyString(), eq("TICKET"), eq(ticketId));
    }

    // ── INTERNAL MESSAGE — NO NOTIFICATION ───────────────────────────────────
    @Test @DisplayName("addMessage — internal note does not trigger notification")
    void addMessage_internalNoteNoNotification() {
        ticket.setAssignedTo(null);

        CreateTicketMessageDTO dto = new CreateTicketMessageDTO();
        dto.setSenderId(agentId);
        dto.setSenderType("admin");
        dto.setMessage("Internal note for the team.");
        dto.setInternal(true);

        TicketMessage saved = new TicketMessage();
        saved.setId(3L);
        saved.setTicketId(ticketId);
        saved.setSenderType("admin");
        saved.setSenderId(agentId);
        saved.setMessage("Internal note for the team.");
        saved.setInternal(true);

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(messageRepo.save(any())).thenReturn(saved);

        messageService.addMessage(ticketId, dto);

        verify(notifHelper, never()).push(any(), any(), any(), any(), any(), any());
    }

    // ── AGENT REPLIES TO ALREADY-ASSIGNED TICKET — NO MATCHING BRANCH ────────
    @Test @DisplayName("addMessage — agent reply on already-assigned ticket sends no extra notification")
    void addMessage_agentReplyOnAssignedTicket_noNotification() {
        ticket.setAssignedTo(agentId); // already assigned

        CreateTicketMessageDTO dto = new CreateTicketMessageDTO();
        dto.setSenderId(agentId);
        dto.setSenderType("admin");
        dto.setMessage("Following up on this ticket.");
        dto.setInternal(false);

        TicketMessage saved = new TicketMessage();
        saved.setId(4L);
        saved.setTicketId(ticketId);

        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(messageRepo.save(any())).thenReturn(saved);

        messageService.addMessage(ticketId, dto);

        verify(notifHelper, never()).push(any(), any(), any(), any(), any(), any());
    }

    // ── GET ALL BY TICKET ─────────────────────────────────────────────────────
    @Test @DisplayName("getAllByTicket — returns all messages including internal")
    void getAllByTicket_returnsAll() {
        TicketMessage m = new TicketMessage();
        m.setTicketId(ticketId);
        when(messageRepo.findByTicketIdOrderByCreatedAtAsc(ticketId)).thenReturn(List.of(m));

        assertThat(messageService.getAllByTicket(ticketId)).hasSize(1);
    }

    // ── GET USER-VISIBLE BY TICKET ────────────────────────────────────────────
    @Test @DisplayName("getUserVisibleByTicket — excludes internal messages")
    void getUserVisibleByTicket_excludesInternal() {
        TicketMessage m = new TicketMessage();
        m.setTicketId(ticketId);
        m.setInternal(false);
        when(messageRepo.findByTicketIdAndIsInternalFalseOrderByCreatedAtAsc(ticketId))
                .thenReturn(List.of(m));

        assertThat(messageService.getUserVisibleByTicket(ticketId)).hasSize(1);
    }
}
