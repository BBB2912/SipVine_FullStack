package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {

    // ── FIND ──────────────────────────────────────────────────────────────────
    Optional<Account> findByEmailAndDeletedAtIsNull(String email);

    Optional<Account> findByEmailAndDeletedAtIsNullOrPhoneAndDeletedAtIsNull(
            String email, String phone);

    List<Account> findByDeletedAtIsNullOrderByCreatedAtDesc();

    List<Account> findByRoleIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID roleId);

    boolean existsByEmailAndDeletedAtIsNull(String email);

    // findByResetToken — used in reset-password to validate the token
    Optional<Account> findByResetTokenAndDeletedAtIsNull(String resetToken);

    // ── UPDATE ────────────────────────────────────────────────────────────────

    @Modifying
    @Transactional
    @Query("UPDATE Account a SET a.status = :status, a.rowVersion = a.rowVersion + 1 " +
           "WHERE a.id = :id AND a.rowVersion = :version AND a.deletedAt IS NULL")
    int updateStatus(@Param("id") UUID id,
                     @Param("status") String status,
                     @Param("version") int version);

    @Modifying
    @Transactional
    @Query("UPDATE Account a SET a.name = :name, a.phone = :phone, " +
           "a.location = :location, a.bio = :bio, a.rowVersion = a.rowVersion + 1 " +
           "WHERE a.id = :id AND a.rowVersion = :version AND a.deletedAt IS NULL")
    int updateProfile(@Param("id") UUID id,
                      @Param("name") String name,
                      @Param("phone") String phone,
                      @Param("location") String location,
                      @Param("bio") String bio,
                      @Param("version") int version);

    // updatePassword — used by reset-password flow only
    @Modifying
    @Transactional
    @Query("UPDATE Account a SET a.passwordHash = :passwordHash, " +
           "a.rowVersion = a.rowVersion + 1 " +
           "WHERE a.id = :id AND a.rowVersion = :version AND a.deletedAt IS NULL")
    int updatePassword(@Param("id") UUID id,
                       @Param("passwordHash") String passwordHash,
                       @Param("version") int version);

    @Modifying
    @Transactional
    @Query("UPDATE Account a SET a.prefTheme = :theme, a.prefCompactView = :compact, " +
           "a.prefDateFormat = :dateFormat, a.rowVersion = a.rowVersion + 1 " +
           "WHERE a.id = :id AND a.rowVersion = :version AND a.deletedAt IS NULL")
    int updatePreferences(@Param("id") UUID id,
                          @Param("theme") String theme,
                          @Param("compact") boolean compact,
                          @Param("dateFormat") String dateFormat,
                          @Param("version") int version);

    @Modifying
    @Transactional
    @Query("UPDATE Account a SET a.lastLoginAt = :now WHERE a.id = :id")
    void updateLastLogin(@Param("id") UUID id,
                         @Param("now") LocalDateTime now);

    @Modifying
    @Transactional
    @Query("UPDATE Account a SET a.deletedAt = :now " +
           "WHERE a.id = :id AND a.deletedAt IS NULL")
    void softDelete(@Param("id") UUID id,
                    @Param("now") LocalDateTime now);

    // ── NOTE ──────────────────────────────────────────────────────────────────
    // updateLockout and reset token saving handled via
    // AccountLockoutService using save() + REQUIRES_NEW propagation
}
