package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.TicketAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment, UUID> {

    // findByTicketId — replaces findByTicketId(UUID)
    List<TicketAttachment> findByTicketIdOrderByCreatedAtAsc(UUID ticketId);

    // findByMessageId — replaces findByMessageId(long)
    List<TicketAttachment> findByMessageIdOrderByCreatedAtAsc(Long messageId);
}
