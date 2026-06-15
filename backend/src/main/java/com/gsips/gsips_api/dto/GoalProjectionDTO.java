package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Goal projection — will the goal be achieved at current investment rate?")
public class GoalProjectionDTO {

    @Schema(description = "Goal ID")
    private UUID goalId;

    @Schema(description = "Goal name")
    private String goalName;

    @Schema(description = "Target amount in rupees")
    private BigDecimal targetAmount;

    @Schema(description = "Target date")
    private LocalDate targetDate;

    @Schema(description = "Amount already invested towards this goal")
    private BigDecimal amountInvested;

    @Schema(description = "Months remaining until target date")
    private long monthsRemaining;

    @Schema(description = "Average monthly investment towards this goal")
    private BigDecimal avgMonthlyInvested;

    @Schema(description = "Projected total at target date = amountInvested + (avgMonthly * monthsRemaining)")
    private BigDecimal projectedAmount;

    @Schema(description = "True if projectedAmount >= targetAmount")
    private boolean willAchieve;

    @Schema(description = "Monthly investment needed to hit target — may differ from current rate")
    private BigDecimal monthlyRequired;

    @Schema(description = "Gap between projectedAmount and targetAmount — 0 if willAchieve is true")
    private BigDecimal shortfall;

    @Schema(description = "Set when no target date or target amount — or if target date has passed")
    private String note;

    @Schema(description = "Set only when target date has already passed")
    private Boolean achieved;

    public GoalProjectionDTO() {}

    public UUID getGoalId()                          { return goalId; }
    public void setGoalId(UUID v)                    { this.goalId = v; }
    public String getGoalName()                      { return goalName; }
    public void setGoalName(String v)                { this.goalName = v; }
    public BigDecimal getTargetAmount()              { return targetAmount; }
    public void setTargetAmount(BigDecimal v)        { this.targetAmount = v; }
    public LocalDate getTargetDate()                 { return targetDate; }
    public void setTargetDate(LocalDate v)           { this.targetDate = v; }
    public BigDecimal getAmountInvested()            { return amountInvested; }
    public void setAmountInvested(BigDecimal v)      { this.amountInvested = v; }
    public long getMonthsRemaining()                 { return monthsRemaining; }
    public void setMonthsRemaining(long v)           { this.monthsRemaining = v; }
    public BigDecimal getAvgMonthlyInvested()        { return avgMonthlyInvested; }
    public void setAvgMonthlyInvested(BigDecimal v)  { this.avgMonthlyInvested = v; }
    public BigDecimal getProjectedAmount()           { return projectedAmount; }
    public void setProjectedAmount(BigDecimal v)     { this.projectedAmount = v; }
    public boolean isWillAchieve()                   { return willAchieve; }
    public void setWillAchieve(boolean v)            { this.willAchieve = v; }
    public BigDecimal getMonthlyRequired()           { return monthlyRequired; }
    public void setMonthlyRequired(BigDecimal v)     { this.monthlyRequired = v; }
    public BigDecimal getShortfall()                 { return shortfall; }
    public void setShortfall(BigDecimal v)           { this.shortfall = v; }
    public String getNote()                          { return note; }
    public void setNote(String v)                    { this.note = v; }
    public Boolean getAchieved()                     { return achieved; }
    public void setAchieved(Boolean v)               { this.achieved = v; }
}
