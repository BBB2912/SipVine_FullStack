package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // findAll (capped at 500) — replaces findAll()
    @Query("SELECT a FROM AuditLog a ORDER BY a.createdAt DESC")
    List<AuditLog> findTop500ByOrderByCreatedAtDesc();

    // findByActorId — replaces findByActorId(UUID)
    List<AuditLog> findByActorIdOrderByCreatedAtDesc(UUID actorId);

    // findByEntity — replaces findByEntity(String, UUID)
    List<AuditLog> findByEntityTypeAndEntityIdOrderByRevisionNoAsc(
            String entityType, UUID entityId);

    // findByAction — replaces findByAction(String)
    List<AuditLog> findByActionOrderByCreatedAtDesc(String action);

    // getNextRevisionNo — replaces manual MAX query
    @Query("SELECT COALESCE(MAX(a.revisionNo), 0) + 1 FROM AuditLog a " +
           "WHERE a.entityType = :entityType AND a.entityId = :entityId")
    int getNextRevisionNo(@Param("entityType") String entityType,
                          @Param("entityId") UUID entityId);
}
