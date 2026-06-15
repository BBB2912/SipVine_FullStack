package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request body for PUT /api/goals/{goalId}
 * Maps to SipGoalService.updateGoal(...)
 * Same fields as CreateSipGoalDTO — kept separate for clarity.
 */
public class UpdateSipGoalDTO {

    @NotBlank(message = "Goal name is required.")
    private String goalName;

    @DecimalMin(value = "0.0", inclusive = false,
                message = "Target amount must be greater than 0 if specified.")
    private BigDecimal targetAmount;

    private LocalDate targetDate;

    @NotNull(message = "Allocation percentage is required.")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Allocation % must be greater than 0.")
    @DecimalMax(value = "100.0",
                message = "Allocation % cannot exceed 100.")
    private BigDecimal allocationPct;

    private int sortOrder = 0;

    public String getGoalName() { return goalName; }
    public void setGoalName(String goalName) { this.goalName = goalName; }
    public BigDecimal getTargetAmount() { return targetAmount; }
    public void setTargetAmount(BigDecimal targetAmount) { this.targetAmount = targetAmount; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public BigDecimal getAllocationPct() { return allocationPct; }
    public void setAllocationPct(BigDecimal allocationPct) { this.allocationPct = allocationPct; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
