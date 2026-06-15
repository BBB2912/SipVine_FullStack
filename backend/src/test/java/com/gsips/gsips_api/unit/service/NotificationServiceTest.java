package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("NotificationService — Notification Management")
class NotificationServiceTest {

    @Mock NotificationRepository     notifRepo;
    @Mock NotificationTypeRepository typeRepo;
    @InjectMocks NotificationServiceImpl notifService;

    private UUID           accountId, typeId;
    private Notification   notif;

    @BeforeEach
    void setUp() {
        accountId = UUID.randomUUID();
        typeId    = UUID.randomUUID();

        notif = new Notification();
        notif.setAccountId(accountId);
        notif.setTypeId(typeId);
        notif.setTitle("New reply on your ticket");
        notif.setBody("Ticket: SIP not recorded");
        notif.setRead(false);
    }

    // ── CREATE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("create — saves notification without typeRepo call")
    void create_success() {
        CreateNotificationDTO dto = new CreateNotificationDTO();
        dto.setAccountId(accountId);
        dto.setTypeId(typeId);
        dto.setTitle("New reply on your ticket");
        dto.setBody("Ticket: SIP not recorded");

        when(notifRepo.save(any())).thenReturn(notif);

        Notification result = notifService.create(dto);
        assertThat(result.getTitle()).isEqualTo("New reply on your ticket");
        assertThat(result.isRead()).isFalse();
        verify(notifRepo).save(any());
    }

    // ── GET BY ACCOUNT ────────────────────────────────────────────────────────

    @Test @DisplayName("getByAccount — returns notifications for account")
    void getByAccount() {
        when(notifRepo.findTop200ByAccountIdOrderByCreatedAtDesc(accountId))
            .thenReturn(List.of(notif));
        assertThat(notifService.getByAccount(accountId)).hasSize(1);
    }

    // ── COUNT UNREAD ──────────────────────────────────────────────────────────

    @Test @DisplayName("countUnread — returns count of unread")
    void countUnread() {
        when(notifRepo.countByAccountIdAndIsReadFalse(accountId)).thenReturn(3L);
        assertThat(notifService.countUnread(accountId)).isEqualTo(3L);
    }

    // ── MARK READ ─────────────────────────────────────────────────────────────

    @Test @DisplayName("markRead — calls repo markRead with id and timestamp")
    void markRead() {
        notifService.markRead(1L);
        verify(notifRepo).markRead(eq(1L), any());
    }

    // ── MARK ALL READ ─────────────────────────────────────────────────────────

    @Test @DisplayName("markAllRead — marks all as read for account")
    void markAllRead() {
        notifService.markAllRead(accountId);
        verify(notifRepo).markAllRead(eq(accountId), any());
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("delete — deletes by id")
    void delete_success() {
        notifService.delete(1L);
        verify(notifRepo).deleteById(1L);
    }

    // ── GET ALL ───────────────────────────────────────────────────────────────

    @Test @DisplayName("getAll — returns all notifications")
    void getAll() {
        when(notifRepo.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(notif));
        assertThat(notifService.getAll()).hasSize(1);
    }
}
