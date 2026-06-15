package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.CreateTicketAttachmentDTO;
import com.gsips.gsips_api.entity.TicketAttachment;
import com.gsips.gsips_api.exception.ResourceNotFoundException;
import com.gsips.gsips_api.repository.TicketAttachmentRepository;
import com.gsips.gsips_api.repository.TicketRepository;
import com.gsips.gsips_api.service.interfaces.TicketAttachmentService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class TicketAttachmentServiceImpl implements TicketAttachmentService {

    @Autowired private TicketAttachmentRepository attachmentRepo;
    @Autowired private TicketRepository ticketRepo;

    @Override
    @Transactional
    public TicketAttachment upload(UUID ticketId, CreateTicketAttachmentDTO dto) {
        ticketRepo.findByIdAndDeletedAtIsNull(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));
        TicketAttachment a = new TicketAttachment();
        a.setTicketId(ticketId);
        a.setMessageId(dto.getMessageId());
        a.setUploaderId(dto.getUploaderId());
        a.setFileName(dto.getFileName());
        a.setFileUrl(dto.getFileUrl());
        a.setFileSize(dto.getFileSize());
        a.setMimeType(dto.getMimeType());
        return attachmentRepo.save(a);
    }

    @Override public TicketAttachment getById(UUID id)          { return attachmentRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("TicketAttachment", id)); }
    @Override public List<TicketAttachment> getByTicket(UUID id) { return attachmentRepo.findByTicketIdOrderByCreatedAtAsc(id); }
    @Override public List<TicketAttachment> getByMessage(Long id){ return attachmentRepo.findByMessageIdOrderByCreatedAtAsc(id); }
    @Override @Transactional public void delete(UUID id)        { getById(id); attachmentRepo.deleteById(id); }
}
