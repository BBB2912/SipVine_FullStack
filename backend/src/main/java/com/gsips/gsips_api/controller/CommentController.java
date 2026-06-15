package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.Comment;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Comments",
     description = "Threaded comments — investor comments on posts, moderator moderates")
@RestController
public class CommentController extends BaseController {

    @Autowired private CommentService commentService;

    // ── ADD COMMENT — accountId from JWT ──────────────────────────────────────
    @Operation(
        summary = "Add a comment to a post",
        description = "AccountId extracted from JWT automatically. " +
                      "Use parentId for threaded replies."
    )
    @PostMapping("/api/posts/{postId}/comments")
    public ResponseEntity<Comment> addComment(
            @PathVariable UUID postId,
            @RequestBody @Valid CreateCommentDTO dto,
            Authentication auth) {
        dto.setAccountId(getAccountId(auth));
        return ResponseEntity.status(201)
                .body(commentService.addComment(postId, dto));
    }

    // ── GET BY POST — all authenticated ───────────────────────────────────────
    @Operation(summary = "Get all comments for a post")
    @GetMapping("/api/posts/{postId}/comments")
    public ResponseEntity<List<Comment>> getByPost(@PathVariable UUID postId) {
        return ResponseEntity.ok(commentService.getByPost(postId));
    }

    // ── GET REPLIES ───────────────────────────────────────────────────────────
    @Operation(summary = "Get replies to a comment")
    @GetMapping("/api/comments/{id}/replies")
    public ResponseEntity<List<Comment>> getReplies(@PathVariable UUID id) {
        return ResponseEntity.ok(commentService.getReplies(id));
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────
    @Operation(summary = "Get a comment by ID")
    @GetMapping("/api/comments/{id}")
    public ResponseEntity<Comment> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(commentService.getById(id));
    }

    // ── STATUS — moderator/admin — blocked by SecurityConfig ─────────────────
    @Operation(summary = "Update comment status — moderator/admin only")
    @PutMapping("/api/comments/{id}/status")
    public ResponseEntity<Comment> updateStatus(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateCommentStatusDTO dto,
            Authentication auth) {
        // SecurityConfig already blocks non-moderator/admin
        return ResponseEntity.ok(commentService.updateStatus(id, dto));
    }

    // ── DELETE — owner or moderator/admin ─────────────────────────────────────
    @Operation(
        summary = "Delete a comment",
        description = "INVESTOR: can delete their own comments only.\n" +
                      "MODERATOR/ADMIN: can delete any comment."
    )
    @DeleteMapping("/api/comments/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            Authentication auth) {
        Comment comment = commentService.getById(id);
        String  role    = getRoleName(auth);
        UUID    caller  = getAccountId(auth);

        boolean isOwner = comment.getAccountId().equals(caller);
        boolean canMod  = "MODERATOR".equals(role) || "SUPER_ADMIN".equals(role) || "ADMIN".equals(role);

        if (!isOwner && !canMod) {
            throw new BusinessRuleException(
                    "Access denied. You can only delete your own comments.");
        }

        commentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
