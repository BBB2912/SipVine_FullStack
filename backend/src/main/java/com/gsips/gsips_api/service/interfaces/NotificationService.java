package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.entity.Notification;
import java.util.List;
import java.util.UUID;

public interface NotificationService {
    Notification create(CreateNotificationDTO dto);
    List<Notification> getAll();                          // ← added for admin
    List<Notification> getByAccount(UUID accountId);
    List<Notification> getUnread(UUID accountId);
    long countUnread(UUID accountId);
    void markRead(long id);
    void markAllRead(UUID accountId);
    void delete(long id);
}
