package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Ticket;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.AccountRepository;
import com.gsips.gsips_api.repository.TicketRepository;
import com.gsips.gsips_api.service.interfaces.TicketService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class TicketServiceImpl implements TicketService {
    @Autowired private AuditLogService auditLogService;


    @Autowired private TicketRepository ticketRepo;
    @Autowired private AccountRepository accountRepo;

    @Override
    @Transactional
    public Ticket create(CreateTicketDTO dto) {
        accountRepo.findById(dto.getAccountId())
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Account", dto.getAccountId()));
        Ticket t = new Ticket();
        t.setAccountId(dto.getAccountId());
        t.setCategoryId(dto.getCategoryId());
        t.setSubject(dto.getSubject().trim());
        t.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        // Priority randomly assigned — investor does not select it
        String[] priorities = {"low", "medium", "high", "urgent"};
        int[] weights = {40, 35, 20, 5};
        int rand = new java.util.Random().nextInt(100);
        String assignedPriority;
        if (rand < weights[0])                           assignedPriority = priorities[0];
        else if (rand < weights[0] + weights[1])         assignedPriority = priorities[1];
        else if (rand < weights[0]+weights[1]+weights[2]) assignedPriority = priorities[2];
        else                                             assignedPriority = priorities[3];
        t.setPriority(assignedPriority);
        t.setStatus("open");
        Ticket saved = ticketRepo.save(t);
        audit("TICKET_CREATED", "ticket", saved.getId(), null,
              "{\"subject\":\"" + dto.getSubject() + "\",\"priority\":\"" + saved.getPriority() + "\"}"); 
        return saved;
    }

    @Override
    public Ticket getById(UUID id) {
        return ticketRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }

    @Override public List<Ticket> getByAccount(UUID accountId)   { return ticketRepo.findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId); }
    @Override public List<Ticket> getAll()                        { return ticketRepo.findByDeletedAtIsNullOrderByCreatedAtDesc(); }
    @Override public List<Ticket> getByStatus(String status)      { return ticketRepo.findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(status); }
    @Override public List<Ticket> getByAssignedTo(UUID adminId)   { return ticketRepo.findByAssignedToAndDeletedAtIsNullOrderByCreatedAtDesc(adminId); }

    @Override
    @Transactional
    public Ticket updateStatus(UUID id, UpdateTicketStatusDTO dto) {
        Ticket t = getById(id);
        String prevStatus = t.getStatus();
        int rows = ticketRepo.updateStatus(id, dto.getStatus(), t.getAssignedTo(), t.getRowVersion());
        if (rows == 0) throw new StaleVersionException("Ticket");
        String tAction = "resolved".equals(dto.getStatus()) ? "TICKET_RESOLVED"
                        : "closed".equals(dto.getStatus()) ? "TICKET_CLOSED"
                        : "TICKET_STATUS_CHANGED";
        audit(tAction, "ticket", id,
              "{\"status\":\"" + prevStatus + "\"}",
              "{\"status\":\"" + dto.getStatus() + "\"}"); 
        return getById(id);
    }

    @Override
    @Transactional
    public Ticket updatePriority(UUID id, UpdateTicketPriorityDTO dto) {
        Ticket t = getById(id);
        int rows = ticketRepo.updatePriority(id, dto.getPriority(), t.getRowVersion());
        if (rows == 0) throw new StaleVersionException("Ticket");
        return getById(id);
    }

    @Override
    @Transactional
    public Ticket assign(UUID id, AssignTicketDTO dto) {
        accountRepo.findById(dto.getAgentId())
                .filter(a -> a.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Agent account", dto.getAgentId()));
        Ticket t = getById(id);
        UUID prevAgent = t.getAssignedTo();
        int rows = ticketRepo.assignTo(id, dto.getAgentId(), t.getRowVersion());
        if (rows == 0) throw new StaleVersionException("Ticket");
        audit("TICKET_ASSIGNED", "ticket", id,
              "{\"assignedTo\":\"" + prevAgent + "\"}",
              "{\"assignedTo\":\"" + dto.getAgentId() + "\"}"); 
        return getById(id);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        getById(id);
        ticketRepo.softDelete(id, LocalDateTime.now());
    }

    // ── AUDIT HELPER ──────────────────────────────────────────────────────────
    private void audit(String action, String entityType,
                       UUID entityId, String oldValues, String newValues) {
        try {
            UUID actorId = null;
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getName() != null) {
                try { actorId = UUID.fromString(auth.getName()); }
                catch (Exception ignored) {}
            }
            CreateAuditLogDTO al = new CreateAuditLogDTO();
            al.setActorId(actorId);
            al.setActorType(actorId != null ? "admin" : "system");
            al.setAction(action);
            al.setEntityType(entityType);
            al.setEntityId(entityId);
            al.setOldValues(oldValues);
            al.setNewValues(newValues);
            auditLogService.log(al);
        } catch (Exception ignored) {
            // audit failure must never break the main action
        }
    }

}
