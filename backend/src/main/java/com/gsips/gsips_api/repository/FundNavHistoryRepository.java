package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.FundNavHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FundNavHistoryRepository
        extends JpaRepository<FundNavHistory, Long> {

    /**
     * Check if NAV already recorded for this fund on this date.
     * Prevents duplicate inserts by the nightly scheduler.
     */
    boolean existsByFundIdAndNavDate(UUID fundId, LocalDate navDate);

    /**
     * Get NAV for a specific fund on a specific date.
     */
    Optional<FundNavHistory> findByFundIdAndNavDate(UUID fundId,
                                                     LocalDate navDate);

    /**
     * Get the most recent NAV before today — i.e. yesterday's NAV.
     * Used for daily gain/loss calculation.
     *
     * Formula: dailyGainLoss = goalUnits × (todayNav - yesterdayNav)
     */
    @Query("SELECT h.navValue FROM FundNavHistory h " +
           "WHERE h.fundId = :fundId " +
           "AND h.navDate < :today " +
           "ORDER BY h.navDate DESC")
    List<BigDecimal> findPreviousNavValues(@Param("fundId") UUID fundId,
                                           @Param("today") LocalDate today);

    /**
     * Get NAV on the first business day of the current month.
     * Used for monthly gain/loss calculation.
     *
     * Formula: monthlyGainLoss = goalUnits × (todayNav - monthStartNav)
     */
    @Query("SELECT h.navValue FROM FundNavHistory h " +
           "WHERE h.fundId = :fundId " +
           "AND h.navDate >= :monthStart " +
           "AND h.navDate < :today " +
           "ORDER BY h.navDate ASC")
    List<BigDecimal> findMonthStartNavValues(@Param("fundId") UUID fundId,
                                              @Param("monthStart") LocalDate monthStart,
                                              @Param("today") LocalDate today);

    /**
     * Get all NAV history for a fund ordered by date descending.
     * Used for NAV chart on frontend.
     */
    @Query("SELECT h FROM FundNavHistory h " +
           "WHERE h.fundId = :fundId " +
           "ORDER BY h.navDate DESC")
    List<FundNavHistory> findAllByFundIdOrderByNavDateDesc(
            @Param("fundId") UUID fundId);

    /**
     * Get last N days of NAV history for chart display.
     */
    @Query(value = "SELECT * FROM fund_nav_history " +
                   "WHERE fund_id = :fundId " +
                   "ORDER BY nav_date DESC LIMIT :days",
           nativeQuery = true)
    List<FundNavHistory> findRecentHistory(@Param("fundId") UUID fundId,
                                            @Param("days") int days);
}
