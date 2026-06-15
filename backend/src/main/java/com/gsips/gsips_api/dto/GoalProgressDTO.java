package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Goal progress — profit-based calculation")
public class GoalProgressDTO {

    private UUID goalId;
    private String goalName;
    private BigDecimal allocationPct;
    private BigDecimal targetAmount;
    private LocalDate targetDate;

    @Schema(description = "Total rupees invested towards this goal")
    private BigDecimal amountInvested;

    @Schema(description = "Total units allocated to this goal")
    private BigDecimal totalUnits;

    private long instalmentCount;

    @Schema(description = "Current market value = totalUnits x currentNav")
    private BigDecimal currentValue;

    @Schema(description = "Overall profit/loss = currentValue - amountInvested. " +
                          "Positive = profit. Negative = loss.")
    private BigDecimal overallGainLoss;

    @Schema(description = "Return % = overallGainLoss / amountInvested x 100")
    private BigDecimal overallGainLossPct;

    @Schema(description = "Today gain/loss = totalUnits x (todayNav - yesterdayNav). " +
                          "Null if yesterday NAV not in history yet.")
    private BigDecimal dailyGainLoss;

    @Schema(description = "This month gain/loss = totalUnits x (todayNav - monthStartNav). " +
                          "Null if month-start NAV not in history yet.")
    private BigDecimal monthlyGainLoss;

    @Schema(description = "True when profit >= targetAmount. " +
                          "Achievement point = amountInvested + targetAmount")
    private boolean goalAchieved;

    @Schema(description = "progressPct = profit / targetAmount x 100. " +
                          "Target means PROFIT target — not portfolio value. " +
                          "0% = no profit yet. 100% = goal achieved. Negative = in loss. " +
                          "Example: invested=12500, target=10000, value=12525 → profit=25 → 0.25%")
    private BigDecimal progressPct;

    @Schema(description = "Remaining profit still needed = targetAmount - profit. " +
                          "0 when goalAchieved = true.")
    private BigDecimal remainingAmount;

    @Schema(description = "achieved | on_track | behind | no_target")
    private String trackStatus;

    private boolean onTrack;

    @Schema(description = "NAV used — from funds table (updated nightly at 11PM)")
    private BigDecimal navUsed;

    @Schema(description = "AMFI published date for this NAV. On weekends = Friday date.")
    private LocalDate navDate;

    @Schema(description = "Today / Yesterday / X days ago")
    private String navAge;

    @Schema(description = "Previous day NAV used for dailyGainLoss")
    private BigDecimal yesterdayNav;

    @Schema(description = "First business day of month NAV used for monthlyGainLoss")
    private BigDecimal monthStartNav;

    public UUID getGoalId()                          { return goalId; }
    public void setGoalId(UUID v)                    { goalId = v; }
    public String getGoalName()                      { return goalName; }
    public void setGoalName(String v)                { goalName = v; }
    public BigDecimal getAllocationPct()              { return allocationPct; }
    public void setAllocationPct(BigDecimal v)       { allocationPct = v; }
    public BigDecimal getTargetAmount()              { return targetAmount; }
    public void setTargetAmount(BigDecimal v)        { targetAmount = v; }
    public LocalDate getTargetDate()                 { return targetDate; }
    public void setTargetDate(LocalDate v)           { targetDate = v; }
    public BigDecimal getAmountInvested()            { return amountInvested; }
    public void setAmountInvested(BigDecimal v)      { amountInvested = v; }
    public BigDecimal getTotalUnits()                { return totalUnits; }
    public void setTotalUnits(BigDecimal v)          { totalUnits = v; }
    public long getInstalmentCount()                 { return instalmentCount; }
    public void setInstalmentCount(long v)           { instalmentCount = v; }
    public BigDecimal getCurrentValue()              { return currentValue; }
    public void setCurrentValue(BigDecimal v)        { currentValue = v; }
    public BigDecimal getOverallGainLoss()           { return overallGainLoss; }
    public void setOverallGainLoss(BigDecimal v)     { overallGainLoss = v; }
    public BigDecimal getOverallGainLossPct()        { return overallGainLossPct; }
    public void setOverallGainLossPct(BigDecimal v)  { overallGainLossPct = v; }
    public BigDecimal getDailyGainLoss()             { return dailyGainLoss; }
    public void setDailyGainLoss(BigDecimal v)       { dailyGainLoss = v; }
    public BigDecimal getMonthlyGainLoss()           { return monthlyGainLoss; }
    public void setMonthlyGainLoss(BigDecimal v)     { monthlyGainLoss = v; }
    public boolean isGoalAchieved()                  { return goalAchieved; }
    public void setGoalAchieved(boolean v)           { goalAchieved = v; }
    public BigDecimal getProgressPct()               { return progressPct; }
    public void setProgressPct(BigDecimal v)         { progressPct = v; }
    public BigDecimal getRemainingAmount()           { return remainingAmount; }
    public void setRemainingAmount(BigDecimal v)     { remainingAmount = v; }
    public String getTrackStatus()                   { return trackStatus; }
    public void setTrackStatus(String v)             { trackStatus = v; }
    public boolean isOnTrack()                       { return onTrack; }
    public void setOnTrack(boolean v)                { onTrack = v; }
    public BigDecimal getNavUsed()                   { return navUsed; }
    public void setNavUsed(BigDecimal v)             { navUsed = v; }
    public LocalDate getNavDate()                    { return navDate; }
    public void setNavDate(LocalDate v)              { navDate = v; }
    public String getNavAge()                        { return navAge; }
    public void setNavAge(String v)                  { navAge = v; }
    public BigDecimal getYesterdayNav()              { return yesterdayNav; }
    public void setYesterdayNav(BigDecimal v)        { yesterdayNav = v; }
    public BigDecimal getMonthStartNav()             { return monthStartNav; }
    public void setMonthStartNav(BigDecimal v)       { monthStartNav = v; }
}
