package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.entity.NotificationType;
import com.gsips.gsips_api.repository.NotificationTypeRepository;
import com.gsips.gsips_api.service.impl.NotificationHelper;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationHelper — Central Notification Dispatch")
class NotificationHelperTest {

    @Mock NotificationService notifService;
    @Mock NotificationTypeRepository typeRepo;
    @InjectMocks NotificationHelper notificationHelper;

    private UUID accountId, entityId, typeId;
    private NotificationType type;

    @BeforeEach
    void setUp() {
        accountId = UUID.randomUUID();
        entityId  = UUID.randomUUID();
        typeId    = UUID.randomUUID();

        type = new NotificationType();
        type.setId(typeId);
        type.setCode("TICKET_RESOLVED");
        type.setLabel("Ticket Resolved");
    }

    // ── PUSH — 6-ARG OVERLOAD ─────────────────────────────────────────────────
    @Test @DisplayName("push (with body) — creates notification when type code found")
    void push_withBody_typeFound() {
        when(typeRepo.findByCode("TICKET_RESOLVED")).thenReturn(Optional.of(type));

        notificationHelper.push("TICKET_RESOLVED", accountId,
                "Your ticket has been resolved",
                "Please review and confirm.",
                "TICKET", entityId);

        ArgumentCaptor<CreateNotificationDTO> captor =
                ArgumentCaptor.forClass(CreateNotificationDTO.class);
        verify(notifService).create(captor.capture());

        CreateNotificationDTO dto = captor.getValue();
        assertEquals(accountId, dto.getAccountId());
        assertEquals(typeId, dto.getTypeId());
        assertEquals("Your ticket has been resolved", dto.getTitle());
        assertEquals("Please review and confirm.", dto.getBody());
        assertEquals("TICKET", dto.getLinkKey());
        assertEquals(entityId, dto.getEntityId());
    }

    // ── PUSH — 5-ARG OVERLOAD (NO BODY) ───────────────────────────────────────
    @Test @DisplayName("push (without body) — creates notification with null body")
    void push_withoutBody_typeFound() {
        when(typeRepo.findByCode("TICKET_RESOLVED")).thenReturn(Optional.of(type));

        notificationHelper.push("TICKET_RESOLVED", accountId,
                "Your ticket has been resolved",
                "TICKET", entityId);

        ArgumentCaptor<CreateNotificationDTO> captor =
                ArgumentCaptor.forClass(CreateNotificationDTO.class);
        verify(notifService).create(captor.capture());

        assertNull(captor.getValue().getBody());
    }

    // ── TYPE NOT FOUND ────────────────────────────────────────────────────────
    @Test @DisplayName("push — does nothing (no exception) when type code not found")
    void push_typeNotFound_noOp() {
        when(typeRepo.findByCode("UNKNOWN_CODE")).thenReturn(Optional.empty());

        notificationHelper.push("UNKNOWN_CODE", accountId,
                "Title", "Body", "LINK", entityId);

        verify(notifService, never()).create(any());
    }

    // ── EXCEPTION SWALLOWING ──────────────────────────────────────────────────
    @Test @DisplayName("push — swallows exception from notification service")
    void push_swallowsException() {
        when(typeRepo.findByCode("TICKET_RESOLVED")).thenReturn(Optional.of(type));
        when(notifService.create(any())).thenThrow(new RuntimeException("DB down"));

        // Should not throw — notification failure must never break the main action
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() ->
                notificationHelper.push("TICKET_RESOLVED", accountId,
                        "Title", "Body", "TICKET", entityId));
    }

    @Test @DisplayName("push — swallows exception from repository lookup")
    void push_swallowsRepoException() {
        when(typeRepo.findByCode(anyString())).thenThrow(new RuntimeException("DB error"));

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() ->
                notificationHelper.push("ANY_CODE", accountId,
                        "Title", "Body", "LINK", entityId));
    }

    // ── helpers ───────────────────────────────────────────────────────────────
    private static void assertEquals(Object expected, Object actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }
    private static void assertNull(Object actual) {
        org.junit.jupiter.api.Assertions.assertNull(actual);
    }
}
