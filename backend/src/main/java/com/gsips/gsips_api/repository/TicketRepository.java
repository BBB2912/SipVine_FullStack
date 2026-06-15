package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    // findById active only — replaces findById(UUID) WHERE deleted_at IS NULL
    Optional<Ticket> findByIdAndDeletedAtIsNull(UUID id);

    // findByAccountId — replaces findByAccountId(UUID)
    List<Ticket> findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID accountId);

    // findAll active — replaces findAll()
    List<Ticket> findByDeletedAtIsNullOrderByCreatedAtDesc();

    // findByStatus — replaces findByStatus(String)
    List<Ticket> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(String status);

    // findByAssignedTo — replaces findByAssignedTo(UUID)
    List<Ticket> findByAssignedToAndDeletedAtIsNullOrderByCreatedAtDesc(UUID assignedTo);

    // updateStatus + assignedTo — replaces sp_ticket_update_status
    @Modifying
    @Query("UPDATE Ticket t SET t.status = :status, t.assignedTo = :assignedTo, " +
           "t.rowVersion = t.rowVersion + 1 " +
           "WHERE t.id = :id AND t.rowVersion = :version AND t.deletedAt IS NULL")
    int updateStatus(@Param("id") UUID id,
                     @Param("status") String status,
                     @Param("assignedTo") UUID assignedTo,
                     @Param("version") int version);

    // updatePriority — replaces sp_ticket_update_priority
    @Modifying
    @Query("UPDATE Ticket t SET t.priority = :priority, t.rowVersion = t.rowVersion + 1 " +
           "WHERE t.id = :id AND t.rowVersion = :version AND t.deletedAt IS NULL")
    int updatePriority(@Param("id") UUID id,
                       @Param("priority") String priority,
                       @Param("version") int version);

    // assignTo — replaces sp_ticket_assign
    @Modifying
    @Query("UPDATE Ticket t SET t.assignedTo = :adminId, t.rowVersion = t.rowVersion + 1 " +
           "WHERE t.id = :id AND t.rowVersion = :version AND t.deletedAt IS NULL")
    int assignTo(@Param("id") UUID id,
                 @Param("adminId") UUID adminId,
                 @Param("version") int version);

    // softDelete — replaces sp_ticket_soft_delete
    @Modifying
    @Query("UPDATE Ticket t SET t.deletedAt = :now WHERE t.id = :id AND t.deletedAt IS NULL")
    void softDelete(@Param("id") UUID id, @Param("now") LocalDateTime now);
}
