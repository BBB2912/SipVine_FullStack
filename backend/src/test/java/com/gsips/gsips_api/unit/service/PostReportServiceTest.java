package com.gsips.gsips_api.unit.service;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.interfaces.AuditLogService;
import com.gsips.gsips_api.service.impl.PostReportServiceImpl;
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
@DisplayName("PostReportService — Report Management")
class PostReportServiceTest {

    @Mock PostReportRepository       reportRepo;
    @Mock PostRepository             postRepo;
    @Mock AuditLogService            auditLogService;
    @InjectMocks PostReportServiceImpl reportService;

    private UUID        reportId, postId, accountId;
    private PostReport  report;
    private Post        post;

    @BeforeEach
    void setUp() {
        reportId  = UUID.randomUUID();
        postId    = UUID.randomUUID();
        accountId = UUID.randomUUID();

        post = new Post();
        post.setId(postId);
        post.setStatus("active");
        post.setReportCount(0);
        post.setRowVersion(0);

        report = new PostReport();
        report.setId(reportId);
        report.setPostId(postId);
        report.setReportedBy(accountId);
        report.setReason("spam");
        report.setStatus("pending");
    }

    // ── REPORT ────────────────────────────────────────────────────────────────

    @Test @DisplayName("report — creates report and increments count")
    void report_success() {
        CreatePostReportDTO dto = new CreatePostReportDTO();
        dto.setReportedBy(accountId);
     
        dto.setReason("spam");

        when(postRepo.findByIdAndDeletedAtIsNull(postId))
            .thenReturn(Optional.of(post));
        when(reportRepo.save(any())).thenReturn(report);

        PostReport result = reportService.report(postId, dto);
        assertThat(result.getReason()).isEqualTo("spam");
        assertThat(result.getStatus()).isEqualTo("pending");
       
    }

    @Test @DisplayName("report — post not found throws ResourceNotFoundException")
    void report_postNotFound() {
        when(postRepo.findByIdAndDeletedAtIsNull(any()))
            .thenReturn(Optional.empty());
        assertThatThrownBy(() ->
            reportService.report(postId, new CreatePostReportDTO()))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── REVIEW ────────────────────────────────────────────────────────────────

    @Test @DisplayName("review — resolves report")
    void review_success() {
        ReviewPostReportDTO dto = new ReviewPostReportDTO();
        dto.setReviewedBy(UUID.randomUUID());
        dto.setStatus("resolved");
        dto.setResolution("Confirmed spam, post flagged");

        when(reportRepo.findById(reportId)).thenReturn(Optional.of(report));
        when(auditLogService.log(any())).thenReturn(null);

        reportService.review(reportId, dto);
        verify(reportRepo).updateStatus(eq(reportId), any(), eq("resolved"),
            eq("Confirmed spam, post flagged"), any());
    }

    @Test @DisplayName("review — report not found throws ResourceNotFoundException")
    void review_notFound() {
        when(reportRepo.findById(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() ->
            reportService.review(UUID.randomUUID(), new ReviewPostReportDTO()))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── GET ───────────────────────────────────────────────────────────────────

    @Test @DisplayName("getAll — returns all reports")
    void getAll() {
        when(reportRepo.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(report));
        assertThat(reportService.getAll()).hasSize(1);
    }

    @Test @DisplayName("getByPost — returns reports for post")
    void getByPost() {
        when(reportRepo.findByPostIdOrderByCreatedAtDesc(postId))
            .thenReturn(List.of(report));
        assertThat(reportService.getByPost(postId)).hasSize(1);
    }
}
