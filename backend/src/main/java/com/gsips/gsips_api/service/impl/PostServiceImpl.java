package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.dto.UpdatePostDTO;
import com.gsips.gsips_api.entity.Post;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.PostRepository;
import com.gsips.gsips_api.service.interfaces.PostService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import com.gsips.gsips_api.dto.CreateAuditLogDTO;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import org.springframework.security.core.context.SecurityContextHolder;
import com.gsips.gsips_api.service.impl.NotificationHelper;
import com.gsips.gsips_api.dto.CreateNotificationDTO;
import com.gsips.gsips_api.repository.NotificationTypeRepository;
import com.gsips.gsips_api.service.interfaces.NotificationService;

@Service
public class PostServiceImpl implements PostService {
    @Autowired private NotificationHelper notifHelper;
    @Autowired private AuditLogService auditLogService;
    @Autowired private NotificationService      notificationService;
    @Autowired private NotificationTypeRepository notifTypeRepo;


    @Autowired private PostRepository postRepo;

    @Override
    @Transactional
    public Post create(CreatePostDTO dto) {
        Post p = new Post();
        p.setAccountId(dto.getAccountId());
        p.setTitle(dto.getTitle());
        p.setContent(dto.getContent());
        p.setInvestedAmt(dto.getInvestedAmt());
        p.setCurrentAmt(dto.getCurrentAmt());
        p.setXirrPct(dto.getXirrPct());
        p.setDurationMonths(dto.getDurationMonths());
        p.setStatus("active");
        Post saved = postRepo.save(p);
        audit("POST_CREATED", "post", saved.getId(), null,
              "{\"title\":\"" + (dto.getTitle() != null ? dto.getTitle() : "") + "\"}");
        return saved;
    }

    @Override
    @Transactional
    public Post update(UUID id, UpdatePostDTO dto) {
        Post post = getById(id);

        // Cannot edit removed or archived post
        if ("removed".equals(post.getStatus()) ||
                "archived".equals(post.getStatus()))
            throw new BusinessRuleException(
                    "Cannot edit a " + post.getStatus() + " post.");

        // Only update fields that were provided
        if (dto.getTitle() != null)
            post.setTitle(dto.getTitle().trim());

        if (dto.getContent() != null && !dto.getContent().trim().isEmpty())
            post.setContent(dto.getContent().trim());

        if (dto.getTags() != null)
            post.setTags(dto.getTags().trim());

        if (dto.getInvestedAmt() != null)
            post.setInvestedAmt(dto.getInvestedAmt());

        if (dto.getCurrentAmt() != null)
            post.setCurrentAmt(dto.getCurrentAmt());

        if (dto.getXirrPct() != null)
            post.setXirrPct(dto.getXirrPct());

        if (dto.getDurationMonths() != null)
            post.setDurationMonths(dto.getDurationMonths());

        return postRepo.save(post);
    }

    @Override
    public Post getById(UUID id) {
        return postRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post", id));
    }

    // All posts including flagged/removed — for moderator/admin
    @Override
    public List<Post> getAll() {
        return postRepo.findAllByDeletedAtIsNullOrderByCreatedAtDesc();
    }

    @Override public List<Post> getAllActive() {
        return postRepo.findAllActive();
    }
    @Override public List<Post> getByAccount(UUID accountId) {
        return postRepo.findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId);
    }
    @Override public List<Post> getByStatus(String status) {
        return postRepo.findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(status);
    }

    @Override
    @Transactional
    public Post updateStatus(UUID id, UpdatePostStatusDTO dto) {
        Post p = getById(id);
        String prevStatus = p.getStatus();
        int rows = postRepo.updateStatus(id, dto.getStatus(), p.getRowVersion());
        if (rows == 0) throw new StaleVersionException("Post");
        String pAction = "flagged".equals(dto.getStatus()) ? "POST_FLAGGED"
                        : "removed".equals(dto.getStatus()) ? "POST_REMOVED"
                        : "active".equals(dto.getStatus()) ? "POST_RESTORED"
                        : "POST_STATUS_CHANGED";
        audit(pAction, "post", id,
              "{\"status\":\"" + prevStatus + "\"}",
              "{\"status\":\"" + dto.getStatus() + "\"}");
        if ("flagged".equals(dto.getStatus()))
            notifHelper.push("POST_FLAGGED", p.getAccountId(),
                  "Your Post Has Been Flagged",
                  "Your post has been flagged for review by a moderator.",
                  "POST", id);
        return getById(id);
    }

    @Override @Transactional
    public Post like(UUID id) {
        Post p = getById(id);
        postRepo.incrementLikeCount(id);
        Post updated = getById(id);
        // Notify post owner only every 5 likes AND only if liker is NOT the post owner
        if (updated.getLikeCount() % 5 == 0) {
            UUID likerId = null;
            try {
                var auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.getName() != null)
                    likerId = UUID.fromString(auth.getName());
            } catch (Exception ignored) {}
            if (likerId != null && !likerId.equals(p.getAccountId())) {
                notify(p.getAccountId(), "POST_LIKED",
                       "Your post reached " + updated.getLikeCount() + " likes!",
                       p.getTitle(),
                       "community/post/" + id, id);
            }
        }
        return updated;
    }
    @Override @Transactional
    public Post unlike(UUID id) {
        getById(id);
        postRepo.decrementLikeCount(id);
        return getById(id);
    }
    @Override @Transactional
    public Post share(UUID id) {
        getById(id);
        postRepo.incrementShareCount(id);
        return getById(id);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Post p = getById(id);
        postRepo.softDelete(id, LocalDateTime.now());
        audit("POST_DELETED", "post", id,
              "{\"title\":\"" + (p.getTitle() != null ? p.getTitle() : "") + "\"}",
              "{\"deletedAt\":\"now\"}");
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
        } catch (Exception ignored) {}
    }


    // ── NOTIFICATION HELPER ───────────────────────────────────────────────────
    private void notify(UUID accountId, String typeCode,
                        String title, String body,
                        String linkKey, UUID entityId) {
        try {
            notifTypeRepo.findByCode(typeCode).ifPresent(type -> {
                CreateNotificationDTO nd = new CreateNotificationDTO();
                nd.setAccountId(accountId);
                nd.setTypeId(type.getId());
                nd.setTitle(title);
                nd.setBody(body);
                nd.setLinkKey(linkKey);
                nd.setEntityId(entityId);
                notificationService.create(nd);
            });
        } catch (Exception ex) {}
    }

}
