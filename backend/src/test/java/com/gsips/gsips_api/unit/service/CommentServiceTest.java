package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.CreateCommentDTO;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.impl.CommentServiceImpl;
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
@DisplayName("CommentService — Post Comments")
class CommentServiceTest {

    @Mock CommentRepository commentRepo;
    @Mock PostRepository    postRepo;
    @Mock com.gsips.gsips_api.service.impl.NotificationHelper notifHelper;
    @InjectMocks CommentServiceImpl commentService;

    private UUID    commentId, postId, accountId, parentId;
    private Comment comment;
    private Post    post;

    @BeforeEach
    void setUp() {
        commentId = UUID.randomUUID();
        postId    = UUID.randomUUID();
        accountId = UUID.randomUUID();
        parentId  = UUID.randomUUID();

        post = new Post();
        post.setId(postId);
        post.setStatus("active");
        post.setCommentCount(0);
        post.setRowVersion(0);

        comment = new Comment();
        comment.setPostId(postId);
        comment.setAccountId(accountId);
        comment.setContent("Great post!");
        comment.setStatus("active");
    }

    // ── CREATE TOP-LEVEL ──────────────────────────────────────────────────────

    @Test @DisplayName("create — top-level comment saved")
    void create_topLevel() {
        CreateCommentDTO dto = new CreateCommentDTO();
        dto.setAccountId(accountId);
        // No setPostId — postId comes from path variable
        dto.setContent("Great post!");

        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        when(commentRepo.save(any())).thenReturn(comment);

        Comment result = commentService.addComment(postId, dto);
        assertThat(result.getContent()).isEqualTo("Great post!");
        assertThat(result.getParentId()).isNull();
        
    }

    // ── CREATE REPLY ──────────────────────────────────────────────────────────

    @Test @DisplayName("create — reply sets parentId")
    void create_reply() {
        CreateCommentDTO dto = new CreateCommentDTO();
        dto.setAccountId(accountId);
        dto.setContent("I agree!");
        dto.setParentId(parentId);

        Comment reply = new Comment();
        reply.setParentId(parentId);
        reply.setContent("I agree!");

        when(postRepo.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        when(commentRepo.findByIdAndDeletedAtIsNull(parentId)).thenReturn(Optional.of(comment));
        when(commentRepo.save(any())).thenReturn(reply);

        Comment result = commentService.addComment(postId, dto);
        assertThat(result.getParentId()).isEqualTo(parentId);
    }

    // ── POST NOT FOUND ────────────────────────────────────────────────────────

    @Test @DisplayName("create — post not found throws ResourceNotFoundException")
    void create_postNotFound() {
        when(postRepo.findByIdAndDeletedAtIsNull(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() ->
            commentService.addComment(postId, new CreateCommentDTO()))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET BY POST ───────────────────────────────────────────────────────────

    @Test @DisplayName("getByPost — returns comments for post")
    void getByPost() {
        when(commentRepo.findByPostIdAndDeletedAtIsNullOrderByCreatedAtAsc(postId))
            .thenReturn(List.of(comment));
        assertThat(commentService.getByPost(postId)).hasSize(1);
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    @Test @DisplayName("delete — soft deletes comment")
    void delete_success() {
        when(commentRepo.findByIdAndDeletedAtIsNull(commentId))
            .thenReturn(Optional.of(comment));
        commentService.delete(commentId);
        verify(commentRepo).softDelete(eq(commentId), any());
    }
}
