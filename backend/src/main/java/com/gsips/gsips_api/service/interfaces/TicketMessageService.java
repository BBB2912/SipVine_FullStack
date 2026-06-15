package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.CreateTicketMessageDTO;
import com.gsips.gsips_api.entity.TicketMessage;
import java.util.List;
import java.util.UUID;

public interface TicketMessageService {
    TicketMessage addMessage(UUID ticketId, CreateTicketMessageDTO dto);
    List<TicketMessage> getAllByTicket(UUID ticketId);
    List<TicketMessage> getUserVisibleByTicket(UUID ticketId);
}
