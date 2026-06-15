package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // All notifications — for admin monitoring
    List<Notification> findAllByOrderByCreatedAtDesc();

    // By account — top 200
    List<Notification> findTop200ByAccountIdOrderByCreatedAtDesc(UUID accountId);

    // Unread by account
    List<Notification> findByAccountIdAndIsReadFalseOrderByCreatedAtDesc(UUID accountId);

    // Count unread
    long countByAccountIdAndIsReadFalse(UUID accountId);

    // Mark single read
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true, n.readAt = :now " +
           "WHERE n.id = :id AND n.isRead = false")
    void markRead(@Param("id") long id, @Param("now") LocalDateTime now);

    // Mark all read for account
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true, n.readAt = :now " +
           "WHERE n.accountId = :accountId AND n.isRead = false")
    void markAllRead(@Param("accountId") UUID accountId,
                     @Param("now") LocalDateTime now);
}
