package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.PostReport;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.PostReportRepository;
import com.gsips.gsips_api.repository.PostRepository;
import com.gsips.gsips_api.service.interfaces.PostReportService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class PostReportServiceImpl implements PostReportService {
    @Autowired private AuditLogService auditLogService;


    @Autowired private PostReportRepository reportRepo;
    @Autowired private PostRepository postRepo;

    @Override
    @Transactional
    public PostReport report(UUID postId, CreatePostReportDTO dto) {
        postRepo.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", postId));
        if (reportRepo.existsByPostIdAndReportedBy(postId, dto.getReportedBy()))
            throw new DuplicateResourceException("You have already reported this post.");

        PostReport r = new PostReport();
        r.setPostId(postId);
        r.setReportedBy(dto.getReportedBy());
        r.setReason(dto.getReason());
        r.setNotes(dto.getNotes());
        r.setStatus("pending");
        return reportRepo.save(r);
    }

    @Override public PostReport getById(UUID id)          { return reportRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("PostReport", id)); }
    @Override public List<PostReport> getByPost(UUID postId) { return reportRepo.findByPostIdOrderByCreatedAtDesc(postId); }
    @Override public List<PostReport> getAll()              { return reportRepo.findAllByOrderByCreatedAtDesc(); }
    @Override public List<PostReport> getByStatus(String s) { return reportRepo.findByStatusOrderByCreatedAtDesc(s); }

    @Override
    @Transactional
    public PostReport review(UUID id, ReviewPostReportDTO dto) {
        getById(id);
        reportRepo.updateStatus(id, dto.getReviewedBy(), dto.getStatus(), dto.getResolution(), LocalDateTime.now());
        PostReport reviewed = getById(id);
        audit("REPORT_REVIEWED", "report", id,
              "{\"status\":\"pending\"}",
              "{\"decision\":\"" + dto.getStatus() + "\",\"note\":\"" + (dto.getResolution() != null ? dto.getResolution() : "") + "\"}"); 
        return reviewed;
    }

    // ── AUDIT HELPER ──────────────────────────────────────────────────────────
    private void audit(String action, String entityType,
                       UUID entityId, String oldValues, String newValues) {
        try {
            UUID actorId = null;
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getName() != null) {
                try { actorId = UUID.fromString(auth.getName()); }
                catch (Exception ignored) {}
            }
            CreateAuditLogDTO al = new CreateAuditLogDTO();
            al.setActorId(actorId);
            al.setActorType(actorId != null ? "admin" : "system");
            al.setAction(action);
            al.setEntityType(entityType);
            al.setEntityId(entityId);
            al.setOldValues(oldValues);
            al.setNewValues(newValues);
            auditLogService.log(al);
        } catch (Exception ignored) {
            // audit failure must never break the main action
        }
    }

}
