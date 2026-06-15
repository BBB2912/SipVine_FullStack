package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.Sip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SipRepository extends JpaRepository<Sip, UUID> {

    Optional<Sip> findByIdAndDeletedAtIsNull(UUID id);

    List<Sip> findByAccountIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID accountId);

    List<Sip> findByDeletedAtIsNullOrderByCreatedAtDesc();

    List<Sip> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(String status);

    // ── SCHEDULER — find SIPs due on a specific day ───────────────────────────
    // Used by SipScheduler to find all active SIPs whose debit day is today
    List<Sip> findByStatusAndSipDayAndDeletedAtIsNull(String status, int sipDay);

    // Active SIPs for portfolio
    List<Sip> findByAccountIdAndStatusAndDeletedAtIsNull(UUID accountId, String status);

    @Modifying
    @Transactional
    @Query("UPDATE Sip s SET s.status = :status, s.rowVersion = s.rowVersion + 1 " +
           "WHERE s.id = :id AND s.rowVersion = :version AND s.deletedAt IS NULL")
    int updateStatus(@Param("id") UUID id,
                     @Param("status") String status,
                     @Param("version") int version);

    @Modifying
    @Transactional
    @Query("UPDATE Sip s SET s.deletedAt = :now WHERE s.id = :id AND s.deletedAt IS NULL")
    void softDelete(@Param("id") UUID id, @Param("now") LocalDateTime now);

    // ── Portfolio aggregation queries ─────────────────────────────────────────

    @Query("SELECT COALESCE(SUM(l.amount), 0) " +
           "FROM SipNavLog l JOIN Sip s ON s.id = l.sipId " +
           "WHERE s.accountId = :accountId " +
           "AND s.deletedAt IS NULL AND l.status = 'recorded'")
    BigDecimal sumTotalInvestedByAccount(@Param("accountId") UUID accountId);

    @Query("SELECT COALESCE(SUM(l.totalUnitsPurchased), 0) " +
           "FROM SipNavLog l JOIN Sip s ON s.id = l.sipId " +
           "WHERE s.accountId = :accountId " +
           "AND s.deletedAt IS NULL AND l.status = 'recorded'")
    BigDecimal sumTotalUnitsByAccount(@Param("accountId") UUID accountId);

    @Query("SELECT COUNT(s) FROM Sip s " +
           "WHERE s.accountId = :accountId " +
           "AND s.status = :status AND s.deletedAt IS NULL")
    long countByAccountAndStatus(@Param("accountId") UUID accountId,
                                  @Param("status") String status);

    @Query("SELECT f.fundType, COALESCE(SUM(l.amount), 0) " +
           "FROM SipNavLog l " +
           "JOIN Sip s ON s.id = l.sipId " +
           "JOIN Fund f ON f.id = s.fundId " +
           "WHERE s.accountId = :accountId " +
           "AND s.deletedAt IS NULL AND l.status = 'recorded' " +
           "GROUP BY f.fundType")
    List<Object[]> sumInvestedByFundType(@Param("accountId") UUID accountId);
}
