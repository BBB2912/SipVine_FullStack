package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.TicketMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketMessageRepository extends JpaRepository<TicketMessage, Long> {

    // findByTicketId — replaces findByTicketId(UUID) all messages (admin view)
    List<TicketMessage> findByTicketIdOrderByCreatedAtAsc(UUID ticketId);

    // findUserVisibleByTicketId — replaces findUserVisibleByTicketId(UUID)
    // isInternal = false means user-visible messages only
    List<TicketMessage> findByTicketIdAndIsInternalFalseOrderByCreatedAtAsc(UUID ticketId);
}
