package com.gsips.gsips_api.repository;

import com.gsips.gsips_api.entity.SipGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface SipGoalRepository extends JpaRepository<SipGoal, UUID> {

    List<SipGoal> findBySipIdOrderBySortOrderAsc(UUID sipId);

    List<SipGoal> findAllByOrderBySipIdAscSortOrderAsc();

    // Investor's own goals — across all their SIPs
    @Query("SELECT g FROM SipGoal g JOIN Sip s ON s.id = g.sipId " +
           "WHERE s.accountId = :accountId AND s.deletedAt IS NULL " +
           "ORDER BY s.id, g.sortOrder")
    List<SipGoal> findByAccountId(@Param("accountId") UUID accountId);

    @Modifying
    @Transactional
    @Query("DELETE FROM SipGoal g WHERE g.sipId = :sipId")
    void deleteBySipId(@Param("sipId") UUID sipId);

    @Query("SELECT COALESCE(SUM(g.allocationPct), 0) FROM SipGoal g WHERE g.sipId = :sipId")
    BigDecimal sumAllocationPctBySipId(@Param("sipId") UUID sipId);

    @Query("SELECT COALESCE(SUM(l.amount * g.allocationPct / 100), 0) " +
           "FROM SipNavLog l JOIN SipGoal g ON g.sipId = l.sipId " +
           "WHERE g.id = :goalId AND l.status = 'recorded'")
    BigDecimal sumInvestedAmountByGoal(@Param("goalId") UUID goalId);

    @Query("SELECT COALESCE(SUM(l.totalUnitsPurchased * g.allocationPct / 100), 0) " +
           "FROM SipNavLog l JOIN SipGoal g ON g.sipId = l.sipId " +
           "WHERE g.id = :goalId AND l.status = 'recorded'")
    BigDecimal sumUnitsByGoal(@Param("goalId") UUID goalId);

    @Query("SELECT COUNT(l) FROM SipNavLog l " +
           "JOIN SipGoal g ON g.sipId = l.sipId " +
           "WHERE g.id = :goalId AND l.status = 'recorded'")
    long countInstalmentsByGoal(@Param("goalId") UUID goalId);
}
