package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CommentRepository extends JpaRepository<Comment, UUID> {

    // findById active only — replaces findById(UUID) WHERE deleted_at IS NULL
    Optional<Comment> findByIdAndDeletedAtIsNull(UUID id);

    // findByPostId — replaces findByPostId(UUID) ordered chronologically
    List<Comment> findByPostIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID postId);

    // findByParentId — replaces findByParentId(UUID)
    List<Comment> findByParentIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID parentId);

    // updateStatus — replaces sp_comment_update_status (optimistic lock)
    @Modifying
    @Query("UPDATE Comment c SET c.status = :status, c.rowVersion = c.rowVersion + 1 " +
           "WHERE c.id = :id AND c.rowVersion = :version AND c.deletedAt IS NULL")
    int updateStatus(@Param("id") UUID id,
                     @Param("status") String status,
                     @Param("version") int version);

    // softDelete — replaces sp_comment_soft_delete
    @Modifying
    @Query("UPDATE Comment c SET c.deletedAt = :now WHERE c.id = :id AND c.deletedAt IS NULL")
    void softDelete(@Param("id") UUID id, @Param("now") LocalDateTime now);
}
