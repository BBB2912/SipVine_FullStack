package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.entity.AuditLog;
import com.gsips.gsips_api.repository.AuditLogRepository;
import com.gsips.gsips_api.service.impl.AuditLogServiceImpl;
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
@DisplayName("AuditLogService — Audit Trail")
class AuditLogServiceTest {

    @Mock AuditLogRepository     auditRepo;
    @InjectMocks AuditLogServiceImpl auditService;

    private UUID entityId, actorId;

    @BeforeEach
    void setUp() {
        entityId = UUID.randomUUID();
        actorId  = UUID.randomUUID();
    }

    @Test @DisplayName("log — creates audit entry with correct fields")
    void log_success() {
        CreateAuditLogDTO dto = new CreateAuditLogDTO();
        dto.setActorId(actorId);
        dto.setActorType("admin");
        dto.setAction("USER_SUSPENDED");
        dto.setEntityType("account");
        dto.setEntityId(entityId);
        dto.setOldValues("{\"status\":\"active\"}");
        dto.setNewValues("{\"status\":\"suspended\"}");

        when(auditRepo.getNextRevisionNo("account", entityId)).thenReturn(2);
        when(auditRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        AuditLog result = auditService.log(dto);
        assertThat(result.getAction()).isEqualTo("USER_SUSPENDED");
        assertThat(result.getActorType()).isEqualTo("admin");
        assertThat(result.getEntityType()).isEqualTo("account");
        assertThat(result.getRevisionNo()).isEqualTo(2);
    }

    @Test @DisplayName("log — system action with null actorId")
    void log_systemAction() {
        CreateAuditLogDTO dto = new CreateAuditLogDTO();
        dto.setActorId(null);
        dto.setActorType("system");
        dto.setAction("FUND_NAV_UPDATED");
        dto.setEntityType("fund");
        dto.setEntityId(entityId);

        when(auditRepo.getNextRevisionNo(any(), any())).thenReturn(1);
        when(auditRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        AuditLog result = auditService.log(dto);
        assertThat(result.getActorType()).isEqualTo("system");
        assertThat(result.getActorId()).isNull();
    }

    @Test @DisplayName("getAll — returns all audit logs")
    void getAll() {
        AuditLog log = new AuditLog();
        log.setAction("USER_LOGIN");
        when(auditRepo.findTop500ByOrderByCreatedAtDesc()).thenReturn(List.of(log));
        assertThat(auditService.getAll()).hasSize(1);
    }

    @Test @DisplayName("getByEntity — returns logs for specific entity")
    void getByEntity() {
        when(auditRepo.findByEntityTypeAndEntityIdOrderByRevisionNoAsc("account", entityId))
            .thenReturn(List.of(new AuditLog()));
        assertThat(auditService.getByEntity("account", entityId)).hasSize(1);
    }

    @Test @DisplayName("getByActor — returns logs by actor")
    void getByActor() {
        when(auditRepo.findByActorIdOrderByCreatedAtDesc(actorId))
            .thenReturn(List.of(new AuditLog()));
        assertThat(auditService.getByActor(actorId)).hasSize(1);
    }
}
