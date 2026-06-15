package com.gsips.gsips_api.controller;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.dto.UpdatePostDTO;
import com.gsips.gsips_api.entity.Post;
import com.gsips.gsips_api.exception.BusinessRuleException;
import com.gsips.gsips_api.service.interfaces.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Posts",
     description = "Community feed — investor sees active posts, moderator/admin see all")
@RestController
@RequestMapping("/api/posts")
public class PostController extends BaseController {

    @Autowired private PostService postService;

    // ── CREATE — investor only ────────────────────────────────────────────────
    @Operation(summary = "Create a community post",
               description = "INVESTOR only. AccountId extracted from JWT automatically.")
    @PostMapping
    public ResponseEntity<Post> create(
            @RequestBody @Valid CreatePostDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"INVESTOR".equals(role) && !"SUPER_ADMIN".equals(role))
            throw new BusinessRuleException("Only investors can create posts.");
        dto.setAccountId(getAccountId(auth));
        return ResponseEntity.status(201).body(postService.create(dto));
    }

    // ── BROWSE FEED — role based ──────────────────────────────────────────────
    @Operation(summary = "Browse post feed",
               description = "INVESTOR/SUPPORT/ANALYST: active posts only.\n" +
                             "MODERATOR/ADMIN: all posts including flagged/removed.\n" +
                             "Filter: ?status=active|flagged|removed|archived (mod/admin only)")
    @GetMapping
    public ResponseEntity<List<Post>> getAll(
            @RequestParam(required = false) String status,
            Authentication auth) {
        String role = getRoleName(auth);

        // Moderator and admin see all posts, can filter by status
        if ("MODERATOR".equals(role) || "SUPER_ADMIN".equals(role) || "ADMIN".equals(role)) {
            if (status != null && !status.isBlank())
                return ResponseEntity.ok(postService.getByStatus(status));
            return ResponseEntity.ok(postService.getAll());
        }

        // Everyone else sees active feed only
        return ResponseEntity.ok(postService.getAllActive());
    }

    // ── MY POSTS — investor own ───────────────────────────────────────────────
    @Operation(summary = "Get my posts",
               description = "Returns posts created by the logged-in investor.")
    @GetMapping("/mine")
    public ResponseEntity<List<Post>> getMyPosts(Authentication auth) {
        String role = getRoleName(auth);
        if (!"INVESTOR".equals(role) && !"SUPER_ADMIN".equals(role))
            throw new BusinessRuleException("Only investors can view their own posts.");
        return ResponseEntity.ok(postService.getByAccount(getAccountId(auth)));
    }

    // ── GET BY ID — all authenticated ─────────────────────────────────────────
    @Operation(summary = "Get a single post by ID")
    @GetMapping("/{id}")
    public ResponseEntity<Post> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(postService.getById(id));
    }

    // ── EDIT — post owner only ────────────────────────────────────────────────
    @Operation(
        summary = "Edit post — owner only",
        description = "INVESTOR: own posts only. Cannot edit removed or archived posts.\n" +
                      "Only provide fields you want to change — others stay unchanged."
    )
    @PutMapping("/{id}")
    public ResponseEntity<Post> update(
            @PathVariable UUID id,
            @RequestBody @Valid UpdatePostDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"INVESTOR".equals(role))
            throw new BusinessRuleException(
                    "Only investors can edit their own posts.");
        Post post = postService.getById(id);
        if (!post.getAccountId().equals(getAccountId(auth)))
            throw new BusinessRuleException(
                    "Access denied. This post does not belong to your account.");
        return ResponseEntity.ok(postService.update(id, dto));
    }

    // ── STATUS — SecurityConfig blocks non-moderator/admin ───────────────────
    @Operation(summary = "Update post status — moderator/admin only")
    @PutMapping("/{id}/status")
    public ResponseEntity<Post> updateStatus(
            @PathVariable UUID id,
            @RequestBody @Valid UpdatePostStatusDTO dto,
            Authentication auth) {
        String role = getRoleName(auth);
        if (!"MODERATOR".equals(role) && !"SUPER_ADMIN".equals(role) && !"ADMIN".equals(role))
            throw new BusinessRuleException(
                    "Only moderators and admins can update post status.");
        return ResponseEntity.ok(postService.updateStatus(id, dto));
    }

    // ── LIKE / UNLIKE / SHARE — all authenticated ─────────────────────────────
    @Operation(summary = "Like a post")
    @PutMapping("/{id}/like")
    public ResponseEntity<Post> like(@PathVariable UUID id) {
        return ResponseEntity.ok(postService.like(id));
    }

    @Operation(summary = "Unlike a post")
    @PutMapping("/{id}/unlike")
    public ResponseEntity<Post> unlike(@PathVariable UUID id) {
        return ResponseEntity.ok(postService.unlike(id));
    }

    @Operation(summary = "Share a post")
    @PutMapping("/{id}/share")
    public ResponseEntity<Post> share(@PathVariable UUID id) {
        return ResponseEntity.ok(postService.share(id));
    }

    // ── DELETE — owner or moderator/admin ─────────────────────────────────────
    @Operation(summary = "Delete a post",
               description = "INVESTOR: own posts only.\n" +
                             "MODERATOR/ADMIN: any post.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            Authentication auth) {
        Post   post   = postService.getById(id);
        String role   = getRoleName(auth);
        UUID   caller = getAccountId(auth);

        boolean isOwner = post.getAccountId().equals(caller);
        boolean canMod  = "MODERATOR".equals(role) || "SUPER_ADMIN".equals(role) || "ADMIN".equals(role);

        if (!isOwner && !canMod)
            throw new BusinessRuleException(
                    "Access denied. You can only delete your own posts.");

        postService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
