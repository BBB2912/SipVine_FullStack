package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Comment;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.CommentRepository;
import com.gsips.gsips_api.repository.PostRepository;
import com.gsips.gsips_api.service.interfaces.CommentService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import com.gsips.gsips_api.entity.Post;
import com.gsips.gsips_api.service.impl.NotificationHelper;

@Service
public class CommentServiceImpl implements CommentService {
    @Autowired private NotificationHelper notifHelper;

    @Autowired private CommentRepository commentRepo;
    @Autowired private PostRepository postRepo;

    private static final int MAX_DEPTH = 4;

    @Override
    @Transactional
    public Comment addComment(UUID postId, CreateCommentDTO dto) {
        postRepo.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post", postId));

        int depth = 0;
        if (dto.getParentId() != null) {
            Comment parent = commentRepo.findByIdAndDeletedAtIsNull(dto.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Comment", dto.getParentId()));
            depth = parent.getDepth() + 1;
            if (depth > MAX_DEPTH)
                throw new BusinessRuleException("Comment depth cannot exceed " + MAX_DEPTH + ".");
        }

        Comment c = new Comment();
        c.setPostId(postId);
        c.setAccountId(dto.getAccountId());
        c.setParentId(dto.getParentId());
        c.setDepth(depth);
        c.setContent(dto.getContent());
        c.setStatus("active");
        Comment saved = commentRepo.save(c);
        // Notify post owner — only for top-level comments (not replies)
        try {
            if (dto.getParentId() == null) {
                Post post = postRepo.findByIdAndDeletedAtIsNull(postId).orElse(null);
                if (post != null && !post.getAccountId().equals(dto.getAccountId())) {
                    notifHelper.push("POST_COMMENTED", post.getAccountId(),
                          "New Comment on Your Post",
                          "Someone commented on your post.",
                          "POST", postId);
                }
            }
        } catch (Exception ignored) {}
        return saved;
    }

    @Override
    public Comment getById(UUID id) {
        return commentRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", id));
    }

    @Override public List<Comment> getByPost(UUID postId)     { return commentRepo.findByPostIdAndDeletedAtIsNullOrderByCreatedAtAsc(postId); }
    @Override public List<Comment> getReplies(UUID parentId)  { return commentRepo.findByParentIdAndDeletedAtIsNullOrderByCreatedAtAsc(parentId); }

    @Override
    @Transactional
    public Comment updateStatus(UUID id, UpdateCommentStatusDTO dto) {
        Comment c = getById(id);
        int rows = commentRepo.updateStatus(id, dto.getStatus(), c.getRowVersion());
        if (rows == 0) throw new StaleVersionException("Comment");
        return getById(id);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        getById(id);
        commentRepo.softDelete(id, LocalDateTime.now());
    }
}
