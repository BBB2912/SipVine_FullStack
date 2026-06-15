package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import com.gsips.gsips_api.service.interfaces.NotificationService;
import com.gsips.gsips_api.service.impl.PostServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("PostService — Community Post Management")
class PostServiceTest {

    @Mock PostRepository             postRepo;
    @Mock AuditLogService            auditLogService;
    @Mock com.gsips.gsips_api.service.impl.NotificationHelper notifHelper;
    @InjectMocks PostServiceImpl     postService;

    private UUID   postId, accountId;
    private Post   post;

    @BeforeEach
    void setUp() {
        postId    = UUID.randomUUID();
        accountId = UUID.randomUUID();
        post = new Post();
        post.setId(postId);
        post.setAccountId(accountId);
        post.setTitle("My SIP Journey");
        post.setContent("6 months in, +18% return");
        post.setStatus("active");
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setShareCount(0);
        post.setRowVersion(0);
    }

    // ── CREATE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("create — saves post with status active")
    void create_success() {
        CreatePostDTO dto = new CreatePostDTO();
        dto.setAccountId(accountId);
        dto.setTitle("My SIP Journey");
        dto.setContent("6 months in, +18% return");

        when(postRepo.save(any())).thenReturn(post);
        when(auditLogService.log(any())).thenReturn(null);

        Post result = postService.create(dto);
        assertThat(result.getStatus()).isEqualTo("active");
        assertThat(result.getTitle()).isEqualTo("My SIP Journey");
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────

    @Test @DisplayName("getById — returns post")
    void getById_found() {
        when(postRepo.findByIdAndDeletedAtIsNull(postId))
            .thenReturn(Optional.of(post));
        assertThat(postService.getById(postId).getTitle()).isEqualTo("My SIP Journey");
    }

    @Test @DisplayName("getById — throws ResourceNotFoundException")
    void getById_notFound() {
        when(postRepo.findByIdAndDeletedAtIsNull(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> postService.getById(UUID.randomUUID()))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── UPDATE STATUS ─────────────────────────────────────────────────────────

    @Test @DisplayName("updateStatus — flags a post")
    void updateStatus_flag() {
        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        when(postRepo.updateStatus(eq(postId), eq("flagged"), eq(0))).thenReturn(1);

        UpdatePostStatusDTO dto = new UpdatePostStatusDTO();
        dto.setStatus("flagged");
        postService.updateStatus(postId, dto);
        verify(postRepo).updateStatus(postId, "flagged", 0);
    }

    @Test @DisplayName("updateStatus — stale version throws exception")
    void updateStatus_stale() {
        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        when(postRepo.updateStatus(any(), any(), anyInt())).thenReturn(0);

        UpdatePostStatusDTO dto = new UpdatePostStatusDTO();
        dto.setStatus("flagged");
        assertThatThrownBy(() -> postService.updateStatus(postId, dto))
            .isInstanceOf(StaleVersionException.class);
    }

    // ── LIKE / UNLIKE ─────────────────────────────────────────────────────────

    @Test @DisplayName("like — increments like count")
    void like_success() {
        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        postService.like(postId);
        verify(postRepo).incrementLikeCount(postId);
    }

    @Test @DisplayName("unlike — decrements like count")
    void unlike_success() {
        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        postService.unlike(postId);
        verify(postRepo).decrementLikeCount(postId);
    }

    @Test @DisplayName("share — increments share count")
    void share_success() {
        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        postService.share(postId);
        verify(postRepo).incrementShareCount(postId);
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("delete — soft deletes post")
    void delete_success() {
        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        postService.delete(postId);
        verify(postRepo).softDelete(eq(postId), any(LocalDateTime.class));
    }

    // ── FEED ──────────────────────────────────────────────────────────────────

    @Test @DisplayName("getActiveFeed — returns active posts only")
    void getActiveFeed() {
        // PostServiceImpl.getAllActive() delegates to postRepo.findAllActive()
        // (a custom @Query excluding 'removed'/'archived' posts) — not
        // findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc().
        when(postRepo.findAllActive())
            .thenReturn(List.of(post));
        assertThat(postService.getAllActive()).hasSize(1);
    }

    @Test @DisplayName("getByAccount — returns posts for account")
    void getByAccount() {
        when(postRepo.findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(accountId))
            .thenReturn(List.of(post));
        assertThat(postService.getByAccount(accountId)).hasSize(1);
    }
}
