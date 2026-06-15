package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.entity.AuditLog;
import com.gsips.gsips_api.repository.AuditLogRepository;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    @Autowired private AuditLogRepository auditRepo;

    @Override
    @Transactional
    public AuditLog log(CreateAuditLogDTO dto) {
        int revisionNo = auditRepo.getNextRevisionNo(dto.getEntityType(), dto.getEntityId());
        AuditLog l = new AuditLog();
        l.setActorId(dto.getActorId());
        l.setActorType(dto.getActorType());
        l.setAction(dto.getAction());
        l.setEntityType(dto.getEntityType());
        l.setEntityId(dto.getEntityId());
        l.setRevisionNo(revisionNo);
        l.setOldValues(dto.getOldValues());
        l.setNewValues(dto.getNewValues());
        l.setIpAddress(dto.getIpAddress());
        return auditRepo.save(l);
    }

    @Override public List<AuditLog> getAll()                              { return auditRepo.findTop500ByOrderByCreatedAtDesc(); }
    @Override public List<AuditLog> getByActor(UUID actorId)             { return auditRepo.findByActorIdOrderByCreatedAtDesc(actorId); }
    @Override public List<AuditLog> getByEntity(String type, UUID id)    { return auditRepo.findByEntityTypeAndEntityIdOrderByRevisionNoAsc(type, id); }
    @Override public List<AuditLog> getByAction(String action)           { return auditRepo.findByActionOrderByCreatedAtDesc(action); }
}
