package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Ticket;
import java.util.List;
import java.util.UUID;

public interface TicketService {
    Ticket create(CreateTicketDTO dto);
    Ticket getById(UUID id);
    List<Ticket> getByAccount(UUID accountId);
    List<Ticket> getAll();
    List<Ticket> getByStatus(String status);
    List<Ticket> getByAssignedTo(UUID adminId);
    Ticket updateStatus(UUID id, UpdateTicketStatusDTO dto);
    Ticket updatePriority(UUID id, UpdateTicketPriorityDTO dto);
    Ticket assign(UUID id, AssignTicketDTO dto);
    void delete(UUID id);
}
