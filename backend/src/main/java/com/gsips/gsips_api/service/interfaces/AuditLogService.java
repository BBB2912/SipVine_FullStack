package com.gsips.gsips_api.service.interfaces;

import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.entity.AuditLog;
import java.util.List;
import java.util.UUID;

public interface AuditLogService {
    AuditLog log(CreateAuditLogDTO dto);
    List<AuditLog> getAll();
    List<AuditLog> getByActor(UUID actorId);
    List<AuditLog> getByEntity(String entityType, UUID entityId);
    List<AuditLog> getByAction(String action);
}
