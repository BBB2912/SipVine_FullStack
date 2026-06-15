package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.PostReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface PostReportRepository extends JpaRepository<PostReport, UUID> {

    // existsByPostAndUser — replaces existsByPostAndUser(UUID, UUID)
    // DB enforces UNIQUE(post_id, reported_by)
    boolean existsByPostIdAndReportedBy(UUID postId, UUID reportedBy);

    // findByPostId — replaces findByPostId(UUID)
    List<PostReport> findByPostIdOrderByCreatedAtDesc(UUID postId);

    // findAll ordered — replaces findAll()
    List<PostReport> findAllByOrderByCreatedAtDesc();

    // findByStatus — replaces findByStatus(String)
    List<PostReport> findByStatusOrderByCreatedAtDesc(String status);

    // updateStatus — replaces sp_post_report_update_status
    @Modifying
    @Query("UPDATE PostReport r SET r.reviewedBy = :reviewedBy, r.status = :status, " +
           "r.resolution = :resolution, r.reviewedAt = :now " +
           "WHERE r.id = :id")
    void updateStatus(@Param("id") UUID id,
                      @Param("reviewedBy") UUID reviewedBy,
                      @Param("status") String status,
                      @Param("resolution") String resolution,
                      @Param("now") LocalDateTime now);
}
