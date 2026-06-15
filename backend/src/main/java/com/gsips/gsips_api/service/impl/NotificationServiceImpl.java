package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.entity.Notification;
import com.gsips.gsips_api.repository.NotificationRepository;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired private NotificationRepository notifRepo;

    @Override
    @Transactional
    public Notification create(CreateNotificationDTO dto) {
        Notification n = new Notification();
        n.setAccountId(dto.getAccountId());
        n.setTypeId(dto.getTypeId());
        n.setTitle(dto.getTitle());
        n.setBody(dto.getBody());
        n.setLinkKey(dto.getLinkKey());
        n.setEntityId(dto.getEntityId());
        n.setRead(false);
        return notifRepo.save(n);
    }

    // All notifications — for admin monitoring
    @Override
    public List<Notification> getAll() {
        return notifRepo.findAllByOrderByCreatedAtDesc();
    }

    @Override public List<Notification> getByAccount(UUID accountId) {
        return notifRepo.findTop200ByAccountIdOrderByCreatedAtDesc(accountId);
    }
    @Override public List<Notification> getUnread(UUID accountId) {
        return notifRepo.findByAccountIdAndIsReadFalseOrderByCreatedAtDesc(accountId);
    }
    @Override public long countUnread(UUID accountId) {
        return notifRepo.countByAccountIdAndIsReadFalse(accountId);
    }
    @Override @Transactional public void markRead(long id) {
        notifRepo.markRead(id, LocalDateTime.now());
    }
    @Override @Transactional public void markAllRead(UUID accountId) {
        notifRepo.markAllRead(accountId, LocalDateTime.now());
    }
    @Override @Transactional public void delete(long id) {
        notifRepo.deleteById(id);
    }
}
