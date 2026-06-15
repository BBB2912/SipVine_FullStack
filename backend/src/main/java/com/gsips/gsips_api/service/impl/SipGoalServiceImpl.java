package com.gsips.gsips_api.service.impl;

import com.gsips.gsips_api.dto.*;
import com.gsips.gsips_api.entity.*;
import com.gsips.gsips_api.exception.*;
import com.gsips.gsips_api.repository.*;
import com.gsips.gsips_api.service.interfaces.SipGoalService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

@Service
public class SipGoalServiceImpl implements SipGoalService {

    private static final Logger log =
            Logger.getLogger(SipGoalServiceImpl.class.getName());

    @Autowired private SipGoalRepository        goalRepo;
    @Autowired private SipRepository            sipRepo;
    @Autowired private SipNavLogRepository      navLogRepo;
    @Autowired private FundRepository           fundRepo;
    @Autowired private FundNavHistoryRepository navHistoryRepo;

    @Override
    @Transactional
    public SipGoal addGoal(UUID sipId, CreateSipGoalDTO dto) {
        sipRepo.findByIdAndDeletedAtIsNull(sipId)
                .orElseThrow(() -> new ResourceNotFoundException("SIP", sipId));

        BigDecimal currentTotal = goalRepo.sumAllocationPctBySipId(sipId);
        if (currentTotal.add(dto.getAllocationPct())
                .compareTo(new BigDecimal("100")) > 0)
            throw new BusinessRuleException(
                    "Adding " + dto.getAllocationPct() +
                    "% would exceed 100%. Currently allocated: " + currentTotal + "%");

        SipGoal g = new SipGoal();
        g.setSipId(sipId);
        g.setGoalName(dto.getGoalName().trim());
        g.setTargetAmount(dto.getTargetAmount());
        g.setTargetDate(dto.getTargetDate());
        g.setAllocationPct(dto.getAllocationPct());
        g.setSortOrder(dto.getSortOrder());
        return goalRepo.save(g);
    }

    @Override
    public SipGoal getById(UUID goalId) {
        return goalRepo.findById(goalId)
                .orElseThrow(() -> new ResourceNotFoundException("SipGoal", goalId));
    }

    @Override public List<SipGoal> getBySip(UUID sipId) {
        return goalRepo.findBySipIdOrderBySortOrderAsc(sipId); }

    @Override public List<SipGoal> getAll() {
        return goalRepo.findAllByOrderBySipIdAscSortOrderAsc(); }

    @Override public List<SipGoal> getByAccount(UUID accountId) {
        return goalRepo.findByAccountId(accountId); }

    @Override
    @Transactional
    public SipGoal updateGoal(UUID goalId, UpdateSipGoalDTO dto) {
        SipGoal existing = getById(goalId);
        BigDecimal othersTotal = goalRepo.sumAllocationPctBySipId(existing.getSipId())
                .subtract(existing.getAllocationPct());
        if (othersTotal.add(dto.getAllocationPct()).compareTo(new BigDecimal("100")) > 0)
            throw new BusinessRuleException("Updated allocation would exceed 100%.");
        existing.setGoalName(dto.getGoalName().trim());
        existing.setTargetAmount(dto.getTargetAmount());
        existing.setTargetDate(dto.getTargetDate());
        existing.setAllocationPct(dto.getAllocationPct());
        existing.setSortOrder(dto.getSortOrder());
        return goalRepo.save(existing);
    }

    @Override @Transactional
    public void deleteGoal(UUID goalId) { getById(goalId); goalRepo.deleteById(goalId); }

    @Override @Transactional
    public void deleteAllForSip(UUID sipId) { goalRepo.deleteBySipId(sipId); }

    @Override
    public GoalProgressDTO getProgress(UUID goalId) {
        SipGoal goal = getById(goalId);

        // Step 1 — Permanent facts from instalment history
        BigDecimal amountInvested = orZero(goalRepo.sumInvestedAmountByGoal(goalId));
        BigDecimal totalUnits     = orZero(goalRepo.sumUnitsByGoal(goalId));
        long instalmentCount      = goalRepo.countInstalmentsByGoal(goalId);

        // Step 2 — Current NAV from DB (updated by 11PM scheduler)
        NavInfo navInfo = resolveNavFromDb(goal);

        // Step 3 — Current value = units x current NAV
        BigDecimal currentValue = BigDecimal.ZERO;
        if (totalUnits.compareTo(BigDecimal.ZERO) > 0 && navInfo.navValue != null) {
            currentValue = totalUnits.multiply(navInfo.navValue)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        // Step 4 — PROFIT = currentValue - amountInvested
        // This is the core metric. Target means profit target.
        // Goal achieved when profit >= targetAmount
        //
        // Example:
        //   SIP=50000, Rent allocation=25%, Rent invested=12500, Target=10000
        //   Day 1: value=12500, profit=0,    progress=0%
        //   Day 2: value=12525, profit=25,   progress=0.25%
        //   Done:  value=22500, profit=10000, progress=100%
        BigDecimal profit = currentValue.subtract(amountInvested);

        // Step 5 — Overall gain/loss %
        BigDecimal overallGainLossPct = BigDecimal.ZERO;
        if (amountInvested.compareTo(BigDecimal.ZERO) > 0) {
            overallGainLossPct = profit
                    .divide(amountInvested, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        // Step 6 — Daily gain/loss = totalUnits x (todayNav - yesterdayNav)
        BigDecimal dailyGainLoss = null;
        BigDecimal yesterdayNav  = null;
        if (navInfo.navValue != null && totalUnits.compareTo(BigDecimal.ZERO) > 0) {
            UUID fundId = resolveFundId(goal);
            if (fundId != null) {
                yesterdayNav = getYesterdayNav(fundId, navInfo.navDate);
                if (yesterdayNav != null)
                    dailyGainLoss = totalUnits
                            .multiply(navInfo.navValue.subtract(yesterdayNav))
                            .setScale(2, RoundingMode.HALF_UP);
            }
        }

        // Step 7 — Monthly gain/loss = totalUnits x (todayNav - monthStartNav)
        BigDecimal monthlyGainLoss = null;
        BigDecimal monthStartNav   = null;
        if (navInfo.navValue != null && totalUnits.compareTo(BigDecimal.ZERO) > 0) {
            UUID fundId = resolveFundId(goal);
            if (fundId != null) {
                monthStartNav = getMonthStartNav(fundId, navInfo.navDate);
                if (monthStartNav != null)
                    monthlyGainLoss = totalUnits
                            .multiply(navInfo.navValue.subtract(monthStartNav))
                            .setScale(2, RoundingMode.HALF_UP);
            }
        }

        // Step 8 — progressPct = profit / targetAmount x 100
        // Target = profit target, NOT portfolio value target
        // 0%   = no profit yet
        // 100% = profit reached target = goal achieved
        // <0   = currently in loss (show red)
        BigDecimal progressPct = BigDecimal.ZERO;
        if (goal.getTargetAmount() != null
                && goal.getTargetAmount().compareTo(BigDecimal.ZERO) > 0) {
            progressPct = profit
                    .divide(goal.getTargetAmount(), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        // Goal achieved when profit >= targetAmount
        boolean goalAchieved = goal.getTargetAmount() != null
                && profit.compareTo(goal.getTargetAmount()) >= 0;

        // Step 9 — remainingAmount = targetAmount - profit
        // How much MORE profit still needed
        // 0 when goal achieved
        BigDecimal remainingAmount = BigDecimal.ZERO;
        if (goal.getTargetAmount() != null) {
            remainingAmount = goal.getTargetAmount()
                    .subtract(profit)
                    .max(BigDecimal.ZERO);
        }

        // Step 10 — On-track check
        boolean onTrack     = false;
        String  trackStatus = "no_target";
        if (goal.getTargetDate() != null && goal.getTargetAmount() != null
                && goal.getTargetAmount().compareTo(BigDecimal.ZERO) > 0) {
            if (goalAchieved) {
                onTrack = true; trackStatus = "achieved";
            } else {
                Sip sip = sipRepo.findByIdAndDeletedAtIsNull(goal.getSipId()).orElse(null);
                if (sip != null) {
                    long totalMonths   = ChronoUnit.MONTHS.between(sip.getStartDate(), goal.getTargetDate());
                    long elapsedMonths = ChronoUnit.MONTHS.between(sip.getStartDate(), LocalDate.now());
                    if (totalMonths > 0) {
                        BigDecimal expectedPct = new BigDecimal(elapsedMonths)
                                .divide(new BigDecimal(totalMonths), 4, RoundingMode.HALF_UP)
                                .multiply(new BigDecimal("100"))
                                .setScale(2, RoundingMode.HALF_UP);
                        onTrack     = progressPct.compareTo(expectedPct) >= 0;
                        trackStatus = onTrack ? "on_track" : "behind";
                    }
                }
            }
        }

        GoalProgressDTO dto = new GoalProgressDTO();
        dto.setGoalId(goalId);
        dto.setGoalName(goal.getGoalName());
        dto.setAllocationPct(goal.getAllocationPct());
        dto.setTargetAmount(goal.getTargetAmount());
        dto.setTargetDate(goal.getTargetDate());
        dto.setAmountInvested(scale2(amountInvested));
        dto.setTotalUnits(totalUnits.setScale(4, RoundingMode.HALF_UP));
        dto.setInstalmentCount(instalmentCount);
        dto.setCurrentValue(scale2(currentValue));
        dto.setOverallGainLoss(scale2(profit));
        dto.setOverallGainLossPct(overallGainLossPct);
        dto.setDailyGainLoss(dailyGainLoss);
        dto.setMonthlyGainLoss(monthlyGainLoss);
        dto.setGoalAchieved(goalAchieved);
        dto.setProgressPct(progressPct);
        dto.setRemainingAmount(scale2(remainingAmount));
        dto.setTrackStatus(trackStatus);
        dto.setOnTrack(onTrack);
        dto.setNavUsed(navInfo.navValue);
        dto.setNavDate(navInfo.navDate);
        dto.setNavAge(navInfo.navAge);
        dto.setYesterdayNav(yesterdayNav);
        dto.setMonthStartNav(monthStartNav);
        return dto;
    }

    @Override
    public GoalProjectionDTO getProjection(UUID goalId) {
        SipGoal goal = getById(goalId);
        BigDecimal amountInvested = orZero(goalRepo.sumInvestedAmountByGoal(goalId));
        long instalmentCount = goalRepo.countInstalmentsByGoal(goalId);

        GoalProjectionDTO dto = new GoalProjectionDTO();
        dto.setGoalId(goalId); dto.setGoalName(goal.getGoalName());
        dto.setTargetAmount(goal.getTargetAmount()); dto.setTargetDate(goal.getTargetDate());
        dto.setAmountInvested(scale2(amountInvested));

        if (goal.getTargetDate() == null || goal.getTargetAmount() == null) {
            dto.setNote("No target date or amount."); return dto; }

        LocalDate today = LocalDate.now(), target = goal.getTargetDate();
        if (today.isAfter(target)) {
            dto.setNote("Target date has already passed.");
            dto.setAchieved(amountInvested.compareTo(goal.getTargetAmount()) >= 0);
            return dto;
        }

        long monthsRemaining = ChronoUnit.MONTHS.between(today, target);
        BigDecimal avgMonthly = BigDecimal.ZERO;
        if (instalmentCount > 0)
            avgMonthly = amountInvested.divide(new BigDecimal(instalmentCount), 2, RoundingMode.HALF_UP);
        else {
            Sip sip = sipRepo.findByIdAndDeletedAtIsNull(goal.getSipId()).orElse(null);
            if (sip != null && sip.getMonthlyAmount() != null)
                avgMonthly = sip.getMonthlyAmount().multiply(goal.getAllocationPct())
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        }

        BigDecimal projected = amountInvested.add(avgMonthly.multiply(new BigDecimal(monthsRemaining)));
        boolean willAchieve = projected.compareTo(goal.getTargetAmount()) >= 0;
        BigDecimal remaining = goal.getTargetAmount().subtract(amountInvested).max(BigDecimal.ZERO);
        BigDecimal monthlyRequired = monthsRemaining > 0
                ? remaining.divide(new BigDecimal(monthsRemaining), 2, RoundingMode.CEILING) : remaining;
        BigDecimal shortfall = willAchieve ? BigDecimal.ZERO
                : goal.getTargetAmount().subtract(projected).setScale(2, RoundingMode.HALF_UP);

        dto.setMonthsRemaining(monthsRemaining);
        dto.setAvgMonthlyInvested(scale2(avgMonthly));
        dto.setProjectedAmount(scale2(projected));
        dto.setWillAchieve(willAchieve);
        dto.setMonthlyRequired(monthlyRequired);
        dto.setShortfall(shortfall);
        dto.setNote(willAchieve ? "You are on track to achieve this goal!"
                : "Increase monthly SIP by Rs." +
                  monthlyRequired.subtract(avgMonthly).max(BigDecimal.ZERO)
                          .setScale(0, RoundingMode.CEILING) + " to reach your goal on time.");
        return dto;
    }

    private NavInfo resolveNavFromDb(SipGoal goal) {
        Sip sip = sipRepo.findByIdAndDeletedAtIsNull(goal.getSipId()).orElse(null);
        if (sip == null || sip.getFundId() == null) return new NavInfo(null, null, "Not available");
        Fund fund = fundRepo.findById(sip.getFundId()).orElse(null);
        if (fund == null || fund.getCurrentNav() == null) return new NavInfo(null, null, "Not available");
        LocalDate navDate = fund.getCurrentNavDate();
        String navAge = "Not available";
        if (navDate != null) {
            long d = ChronoUnit.DAYS.between(navDate, LocalDate.now());
            navAge = d == 0 ? "Today" : d == 1 ? "Yesterday" : d + " days ago";
        }
        return new NavInfo(fund.getCurrentNav(), navDate, navAge);
    }

    private UUID resolveFundId(SipGoal goal) {
        Sip sip = sipRepo.findByIdAndDeletedAtIsNull(goal.getSipId()).orElse(null);
        return sip != null ? sip.getFundId() : null;
    }

    private BigDecimal getYesterdayNav(UUID fundId, LocalDate today) {
        try {
            List<BigDecimal> v = navHistoryRepo.findPreviousNavValues(
                    fundId, today != null ? today : LocalDate.now());
            return v.isEmpty() ? null : v.get(0);
        } catch (Exception e) { return null; }
    }

    private BigDecimal getMonthStartNav(UUID fundId, LocalDate today) {
        try {
            LocalDate t = today != null ? today : LocalDate.now();
            List<BigDecimal> v = navHistoryRepo.findMonthStartNavValues(
                    fundId, t.withDayOfMonth(1), t);
            return v.isEmpty() ? null : v.get(0);
        } catch (Exception e) { return null; }
    }

    private static class NavInfo {
        final BigDecimal navValue; final LocalDate navDate; final String navAge;
        NavInfo(BigDecimal v, LocalDate d, String a) { navValue=v; navDate=d; navAge=a; }
    }

    private BigDecimal orZero(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }
    private BigDecimal scale2(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
}
