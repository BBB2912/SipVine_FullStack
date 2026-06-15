package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Fund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FundRepository extends JpaRepository<Fund, UUID> {

    Optional<Fund> findByAmfiSchemeCode(String amfiSchemeCode);

    boolean existsByAmfiSchemeCode(String amfiSchemeCode);

    List<Fund> findByIsActiveTrueOrderByAmfiSchemeNameAsc();

    @Query("SELECT f FROM Fund f WHERE f.amfiSchemeName LIKE %:keyword%")
    List<Fund> searchByName(@Param("keyword") String keyword);

    // ── SCHEDULER — fetch only funds that have a valid AMFI scheme code ───────
    // These are the only funds we can update NAV for automatically.
    // Funds without scheme code need manual NAV entry via PUT /api/funds/{id}/nav
    List<Fund> findByIsActiveTrueAndAmfiSchemeCodeIsNotNull();

    // ── NAV update queries ─────────────────────────────────────────────────────

    @Modifying
    @Transactional
    @Query("UPDATE Fund f SET " +
           "f.currentNav = :nav, " +
           "f.currentNavDate = :navDate, " +
           "f.navLastFetchedAt = :fetchedAt, " +
           "f.navFetchFailed = false, " +
           "f.navFetchError = null " +
           "WHERE f.id = :id")
    void updateNavSuccess(@Param("id") UUID id,
                          @Param("nav") BigDecimal nav,
                          @Param("navDate") LocalDate navDate,
                          @Param("fetchedAt") LocalDateTime fetchedAt);

    @Modifying
    @Transactional
    @Query("UPDATE Fund f SET " +
           "f.navLastFetchedAt = :fetchedAt, " +
           "f.navFetchFailed = true, " +
           "f.navFetchError = :error " +
           "WHERE f.id = :id")
    void updateNavFailure(@Param("id") UUID id,
                          @Param("fetchedAt") LocalDateTime fetchedAt,
                          @Param("error") String error);

    @Modifying
    @Transactional
    @Query("UPDATE Fund f SET f.currentNav = :nav, f.currentNavDate = :navDate " +
           "WHERE f.id = :id")
    void updateNav(@Param("id") UUID id,
                   @Param("nav") BigDecimal nav,
                   @Param("navDate") LocalDate navDate);

    @Modifying
    @Transactional
    @Query("UPDATE Fund f SET f.isActive = :active WHERE f.id = :id")
    void setActive(@Param("id") UUID id, @Param("active") boolean active);

    // Funds with failed NAV fetch — for admin monitoring
    List<Fund> findByNavFetchFailedTrue();
}
