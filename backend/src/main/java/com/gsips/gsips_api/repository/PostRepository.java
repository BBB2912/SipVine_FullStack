package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Post;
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
public interface PostRepository extends JpaRepository<Post, UUID> {

    Optional<Post> findByIdAndDeletedAtIsNull(UUID id);

    // All posts not deleted — for moderator/admin (includes flagged/removed)
    List<Post> findAllByDeletedAtIsNullOrderByCreatedAtDesc();

    // Active posts only — public feed for investors
    @Query("SELECT p FROM Post p WHERE p.deletedAt IS NULL " +
           "AND p.status NOT IN ('removed', 'archived') ORDER BY p.createdAt DESC")
    List<Post> findAllActive();

    List<Post> findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID accountId);

    List<Post> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(String status);

    @Modifying
    @Query("UPDATE Post p SET p.status = :status, p.rowVersion = p.rowVersion + 1 " +
           "WHERE p.id = :id AND p.rowVersion = :version AND p.deletedAt IS NULL")
    int updateStatus(@Param("id") UUID id,
                     @Param("status") String status,
                     @Param("version") int version);

    @Modifying
    @Query("UPDATE Post p SET p.likeCount = p.likeCount + 1 " +
           "WHERE p.id = :id AND p.deletedAt IS NULL")
    void incrementLikeCount(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Post p SET p.likeCount = CASE WHEN p.likeCount > 0 " +
           "THEN p.likeCount - 1 ELSE 0 END " +
           "WHERE p.id = :id AND p.deletedAt IS NULL")
    void decrementLikeCount(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Post p SET p.shareCount = p.shareCount + 1 " +
           "WHERE p.id = :id AND p.deletedAt IS NULL")
    void incrementShareCount(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Post p SET p.deletedAt = :now " +
           "WHERE p.id = :id AND p.deletedAt IS NULL")
    void softDelete(@Param("id") UUID id, @Param("now") LocalDateTime now);
}
