package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.SipNavLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface SipNavLogRepository extends JpaRepository<SipNavLog, Long> {

    List<SipNavLog> findBySipIdOrderByInstalmentNoAsc(UUID sipId);

    @Query("SELECT COALESCE(MAX(l.instalmentNo), 0) + 1 " +
           "FROM SipNavLog l WHERE l.sipId = :sipId")
    int getNextInstalmentNo(@Param("sipId") UUID sipId);

    @Query("SELECT COALESCE(SUM(l.totalUnitsPurchased), 0) FROM SipNavLog l " +
           "WHERE l.sipId = :sipId AND l.status = 'recorded'")
    BigDecimal sumTotalUnitsBySipId(@Param("sipId") UUID sipId);

    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM SipNavLog l " +
           "WHERE l.sipId = :sipId AND l.status = 'recorded'")
    BigDecimal sumTotalAmountBySipId(@Param("sipId") UUID sipId);

    // ── FIXED — PostgreSQL compatible (was using MySQL YEAR/MONTH functions) ──
    @Query(value =
           "SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END " +
           "FROM sip_nav_log " +
           "WHERE sip_id = :sipId " +
           "AND EXTRACT(YEAR  FROM instalment_date) = :year " +
           "AND EXTRACT(MONTH FROM instalment_date) = :month",
           nativeQuery = true)
    boolean existsForMonth(@Param("sipId") UUID sipId,
                           @Param("year")  int year,
                           @Param("month") int month);

    // Portfolio queries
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
}
