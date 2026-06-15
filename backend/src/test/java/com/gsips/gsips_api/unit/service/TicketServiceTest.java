package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import com.gsips.gsips_api.service.impl.NotificationHelper;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import com.gsips.gsips_api.service.impl.TicketServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("TicketService — Ticket Lifecycle")
class TicketServiceTest {

    @Mock TicketRepository                     ticketRepo;
    @Mock TicketCategoryRepository             categoryRepo;
    @Mock AccountRepository                    accountRepo;
    @Mock AuditLogService                      auditLogService;
    @Mock com.gsips.gsips_api.service.impl.NotificationHelper notifHelper;
    @InjectMocks TicketServiceImpl             ticketService;

    private UUID        ticketId, accountId, categoryId, agentId;
    private Ticket      ticket;
    private TicketCategory category;

    @BeforeEach
    void setUp() {
        ticketId   = UUID.randomUUID();
        accountId  = UUID.randomUUID();
        categoryId = UUID.randomUUID();
        agentId    = UUID.randomUUID();

        category = new TicketCategory();
        category.setId(categoryId);
        category.setName("SIP Issues");

        ticket = new Ticket();
        ticket.setId(ticketId);
        ticket.setAccountId(accountId);
        ticket.setCategoryId(categoryId);
        ticket.setSubject("SIP not recorded");
        ticket.setDescription("Instalment not showing");
        ticket.setPriority("high");
        ticket.setStatus("open");
        ticket.setRowVersion(0);
    }

    // ── CREATE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("create — success with subject and description")
    void create_success() {
        CreateTicketDTO dto = new CreateTicketDTO();
        dto.setAccountId(accountId);
        dto.setCategoryId(categoryId);
        dto.setSubject("SIP not recorded");
        dto.setDescription("Instalment not showing in goal progress");
        dto.setPriority("high");

        when(categoryRepo.findById(categoryId)).thenReturn(Optional.of(category));
        when(ticketRepo.save(any())).thenReturn(ticket);
        when(auditLogService.log(any())).thenReturn(null);
        // accountRepo called by TicketServiceImpl.create() to verify account exists
        com.gsips.gsips_api.entity.Account acc = new com.gsips.gsips_api.entity.Account();
        acc.setId(accountId);
        when(accountRepo.findById(accountId)).thenReturn(Optional.of(acc));

        Ticket result = ticketService.create(dto);
        assertThat(result.getSubject()).isEqualTo("SIP not recorded");
        assertThat(result.getStatus()).isEqualTo("open");
    }

    @Test @DisplayName("create — category not found throws ResourceNotFoundException")
    void create_categoryNotFound() {
        CreateTicketDTO dto = new CreateTicketDTO();
        dto.setCategoryId(UUID.randomUUID());
        dto.setSubject("Test"); dto.setPriority("low");
        when(categoryRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ticketService.create(dto))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────

    @Test @DisplayName("getById — returns ticket")
    void getById_found() {
        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        assertThat(ticketService.getById(ticketId).getSubject()).isEqualTo("SIP not recorded");
    }

    @Test @DisplayName("getById — not found throws ResourceNotFoundException")
    void getById_notFound() {
        when(ticketRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ticketService.getById(UUID.randomUUID()))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── UPDATE STATUS ─────────────────────────────────────────────────────────

    @Test @DisplayName("updateStatus — open to in_progress succeeds")
    void updateStatus_success() {
        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(ticketRepo.updateStatus(eq(ticketId), eq("in_progress"),
            any(), eq(0))).thenReturn(1);

        UpdateTicketStatusDTO dto = new UpdateTicketStatusDTO();
        dto.setStatus("in_progress");

        Ticket updated = ticketService.updateStatus(ticketId, dto);
        verify(ticketRepo).updateStatus(eq(ticketId), eq("in_progress"), any(), eq(0));
    }

    @Test @DisplayName("updateStatus — stale version throws StaleVersionException")
    void updateStatus_staleVersion() {
        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(ticketRepo.updateStatus(any(), any(), any(), anyInt())).thenReturn(0);

        UpdateTicketStatusDTO dto = new UpdateTicketStatusDTO();
        dto.setStatus("in_progress");
        assertThatThrownBy(() -> ticketService.updateStatus(ticketId, dto))
            .isInstanceOf(StaleVersionException.class);
    }

    // ── ASSIGN ────────────────────────────────────────────────────────────────

    @Test @DisplayName("assign — assigns agent successfully")
    void assign_success() {
        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(ticketRepo.assignTo(eq(ticketId), eq(agentId), eq(0))).thenReturn(1);
        com.gsips.gsips_api.entity.Account agent = new com.gsips.gsips_api.entity.Account();
        agent.setId(agentId);
        when(accountRepo.findById(agentId)).thenReturn(Optional.of(agent));

        AssignTicketDTO dto = new AssignTicketDTO();
        dto.setAgentId(agentId);

        ticketService.assign(ticketId, dto);
        verify(ticketRepo).assignTo(ticketId, agentId, 0);
    }

    @Test @DisplayName("assign — stale version throws StaleVersionException")
    void assign_stale() {
        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(ticketRepo.assignTo(any(), any(), anyInt())).thenReturn(0);

        // TicketServiceImpl.assign() first verifies the agent account exists via
        // accountRepo.findById(dto.getAgentId()).filter(...).orElseThrow(...) —
        // without this stub it returns Optional.empty(), throwing
        // ResourceNotFoundException("Agent account", ...) BEFORE the stale-version
        // check (ticketRepo.assignTo returning 0) is ever reached.
        com.gsips.gsips_api.entity.Account agent = new com.gsips.gsips_api.entity.Account();
        agent.setId(agentId);
        when(accountRepo.findById(agentId)).thenReturn(Optional.of(agent));

        AssignTicketDTO dto = new AssignTicketDTO();
        dto.setAgentId(agentId);
        assertThatThrownBy(() -> ticketService.assign(ticketId, dto))
            .isInstanceOf(StaleVersionException.class);
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("delete — soft deletes ticket")
    void delete_success() {
        when(ticketRepo.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        ticketService.delete(ticketId);
        verify(ticketRepo).softDelete(eq(ticketId), any());
    }

    // ── GET ALL ───────────────────────────────────────────────────────────────

    @Test @DisplayName("getAll — returns list of tickets")
    void getAll_returnsList() {
        when(ticketRepo.findByDeletedAtIsNullOrderByCreatedAtDesc())
            .thenReturn(List.of(ticket));
        assertThat(ticketService.getAll()).hasSize(1);
    }

    @Test @DisplayName("getByAccount — filters by accountId")
    void getByAccount() {
        when(ticketRepo.findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId))
            .thenReturn(List.of(ticket));
        assertThat(ticketService.getByAccount(accountId)).hasSize(1);
    }
}
