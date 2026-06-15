package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.impl.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
@DisplayName("Fund, Post, Ticket and Notification Service Tests")
class MiscServiceTest {

    // ── FUND ──────────────────────────────────────────────────────────────────
    @Mock FundRepository fundRepo;
    @InjectMocks FundServiceImpl fundService;

    // ── POST ──────────────────────────────────────────────────────────────────
    @Mock PostRepository postRepo;
    @Mock com.gsips.gsips_api.service.impl.NotificationHelper postNotifHelper;
    @Mock com.gsips.gsips_api.service.interfaces.AuditLogService postAuditService;
    @InjectMocks PostServiceImpl postService;

    // ── NOTIFICATION ──────────────────────────────────────────────────────────
    @Mock NotificationRepository notifRepo;
    @InjectMocks NotificationServiceImpl notifService;

    private UUID id;
    private Fund sampleFund;
    private Post samplePost;

    @BeforeEach
    void setUp() {
        id = UUID.randomUUID();
        sampleFund = new Fund();
        sampleFund.setId(id);
        sampleFund.setAmfiSchemeCode("120503");
        sampleFund.setAmfiSchemeName("HDFC Mid Cap");
        sampleFund.setFundType("equity");
        sampleFund.setCurrentNav(new BigDecimal("95.42"));
        sampleFund.setCurrentNavDate(LocalDate.now());
        sampleFund.setActive(true);

        samplePost = new Post();
        samplePost.setId(id);
        samplePost.setAccountId(UUID.randomUUID());
        samplePost.setContent("My SIP journey");
        samplePost.setStatus("active");
        samplePost.setLikeCount(0);
        samplePost.setShareCount(0);
        samplePost.setRowVersion(0);
    }

    // ── FUND TESTS ────────────────────────────────────────────────────────────
    @Test @DisplayName("Fund.create — success")
    void fundCreate_success() {
        CreateFundDTO dto = new CreateFundDTO();
        dto.setAmfiSchemeCode("120503");
        dto.setAmfiSchemeName("HDFC Mid Cap");
        dto.setFundType("equity");
        dto.setCurrentNav(new BigDecimal("95.42"));
        when(fundRepo.existsByAmfiSchemeCode("120503")).thenReturn(false);
        when(fundRepo.save(any())).thenReturn(sampleFund);
        assertThat(fundService.create(dto)).isNotNull();
    }

    @Test @DisplayName("Fund.create — throws DuplicateResourceException")
    void fundCreate_duplicate() {
        CreateFundDTO dto = new CreateFundDTO();
        dto.setAmfiSchemeCode("120503");
        dto.setAmfiSchemeName("HDFC Mid Cap");
        dto.setFundType("equity");
        when(fundRepo.existsByAmfiSchemeCode("120503")).thenReturn(true);
        assertThatThrownBy(() -> fundService.create(dto))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test @DisplayName("Fund.getById — returns fund")
    void fundGetById_found() {
        when(fundRepo.findById(id)).thenReturn(Optional.of(sampleFund));
        assertThat(fundService.getById(id).getAmfiSchemeCode()).isEqualTo("120503");
    }

    @Test @DisplayName("Fund.getById — throws ResourceNotFoundException")
    void fundGetById_notFound() {
        when(fundRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> fundService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("Fund.search — throws for blank keyword")
    void fundSearch_blank() {
        assertThatThrownBy(() -> fundService.search("  "))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test @DisplayName("Fund.search — returns results")
    void fundSearch_results() {
        when(fundRepo.searchByName("HDFC")).thenReturn(List.of(sampleFund));
        assertThat(fundService.search("HDFC")).hasSize(1);
    }

    @Test @DisplayName("Fund.getAllActive — returns active funds")
    void fundGetAllActive() {
        when(fundRepo.findByIsActiveTrueOrderByAmfiSchemeNameAsc())
                .thenReturn(List.of(sampleFund));
        assertThat(fundService.getAllActive()).hasSize(1);
    }

    @Test @DisplayName("Fund.updateNav — updates fund NAV")
    void fundUpdateNav_success() {
        UpdateNavDTO dto = new UpdateNavDTO();
        dto.setNav(new BigDecimal("100.00"));
        dto.setNavDate(LocalDate.now());
        when(fundRepo.findById(id)).thenReturn(Optional.of(sampleFund));
        doNothing().when(fundRepo).updateNav(any(), any(), any());
        assertThat(fundService.updateNav(id, dto)).isNotNull();
    }

    @Test @DisplayName("Fund.setActive — deactivates fund")
    void fundSetActive_deactivate() {
        SetActiveDTO dto = new SetActiveDTO();
        dto.setActive(false);
        when(fundRepo.findById(id)).thenReturn(Optional.of(sampleFund));
        doNothing().when(fundRepo).setActive(any(), anyBoolean());
        fundService.setActive(id, dto);
        verify(fundRepo).setActive(id, false);
    }

    // ── POST TESTS ────────────────────────────────────────────────────────────
    @Test @DisplayName("Post.create — success")
    void postCreate_success() {
        CreatePostDTO dto = new CreatePostDTO();
        dto.setAccountId(UUID.randomUUID());
        dto.setContent("My SIP story");
        when(postRepo.save(any())).thenReturn(samplePost);
        assertThat(postService.create(dto)).isNotNull();
    }

    @Test @DisplayName("Post.getById — found")
    void postGetById_found() {
        when(postRepo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(samplePost));
        assertThat(postService.getById(id)).isNotNull();
    }

    @Test @DisplayName("Post.getById — throws ResourceNotFoundException")
    void postGetById_notFound() {
        when(postRepo.findByIdAndDeletedAtIsNull(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> postService.getById(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("Post.like — increments like count")
    void postLike() {
        when(postRepo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(samplePost));
        doNothing().when(postRepo).incrementLikeCount(id);
        postService.like(id);
        verify(postRepo).incrementLikeCount(id);
    }

    @Test @DisplayName("Post.unlike — decrements like count")
    void postUnlike() {
        when(postRepo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(samplePost));
        doNothing().when(postRepo).decrementLikeCount(id);
        postService.unlike(id);
        verify(postRepo).decrementLikeCount(id);
    }

    @Test @DisplayName("Post.share — increments share count")
    void postShare() {
        when(postRepo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(samplePost));
        doNothing().when(postRepo).incrementShareCount(id);
        postService.share(id);
        verify(postRepo).incrementShareCount(id);
    }

    @Test @DisplayName("Post.updateStatus — success")
    void postUpdateStatus_success() {
        UpdatePostStatusDTO dto = new UpdatePostStatusDTO();
        dto.setStatus("flagged");
        when(postRepo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(samplePost));
        when(postRepo.updateStatus(id, "flagged", 0)).thenReturn(1);
        assertThat(postService.updateStatus(id, dto)).isNotNull();
    }

    @Test @DisplayName("Post.updateStatus — throws StaleVersionException")
    void postUpdateStatus_stale() {
        UpdatePostStatusDTO dto = new UpdatePostStatusDTO();
        dto.setStatus("flagged");
        when(postRepo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(samplePost));
        when(postRepo.updateStatus(any(), any(), anyInt())).thenReturn(0);
        assertThatThrownBy(() -> postService.updateStatus(id, dto))
                .isInstanceOf(StaleVersionException.class);
    }

    @Test @DisplayName("Post.delete — soft deletes post")
    void postDelete_success() {
        when(postRepo.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(samplePost));
        doNothing().when(postRepo).softDelete(any(), any());
        postService.delete(id);
        verify(postRepo).softDelete(eq(id), any(LocalDateTime.class));
    }

    // ── NOTIFICATION TESTS ────────────────────────────────────────────────────
    @Test @DisplayName("Notification.create — success")
    void notifCreate_success() {
        UUID accountId = UUID.randomUUID();
        Notification notif = new Notification();
        notif.setId(1L);
        notif.setAccountId(accountId);
        notif.setTitle("Test");
        notif.setRead(false);
        CreateNotificationDTO dto = new CreateNotificationDTO();
        dto.setAccountId(accountId);
        dto.setTypeId(UUID.randomUUID());
        dto.setTitle("Test");
        when(notifRepo.save(any())).thenReturn(notif);
        assertThat(notifService.create(dto).isRead()).isFalse();
    }

    @Test @DisplayName("Notification.countUnread — returns count")
    void notifCountUnread() {
        UUID accountId = UUID.randomUUID();
        when(notifRepo.countByAccountIdAndIsReadFalse(accountId)).thenReturn(5L);
        assertThat(notifService.countUnread(accountId)).isEqualTo(5L);
    }

    @Test @DisplayName("Notification.markAllRead — calls repository")
    void notifMarkAllRead() {
        UUID accountId = UUID.randomUUID();
        doNothing().when(notifRepo).markAllRead(any(), any());
        notifService.markAllRead(accountId);
        verify(notifRepo).markAllRead(eq(accountId), any(LocalDateTime.class));
    }

    @Test @DisplayName("Notification.delete — calls deleteById")
    void notifDelete() {
        doNothing().when(notifRepo).deleteById(1L);
        notifService.delete(1L);
        verify(notifRepo).deleteById(1L);
    }
}
