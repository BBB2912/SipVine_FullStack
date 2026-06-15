package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.CreateTicketAttachmentDTO;
import com.gsips.gsips_api.entity.TicketAttachment;
import java.util.List;
import java.util.UUID;

public interface TicketAttachmentService {
    TicketAttachment upload(UUID ticketId, CreateTicketAttachmentDTO dto);
    TicketAttachment getById(UUID id);
    List<TicketAttachment> getByTicket(UUID ticketId);
    List<TicketAttachment> getByMessage(Long messageId);
    void delete(UUID id);
}
