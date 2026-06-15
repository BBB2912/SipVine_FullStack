package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Full instalment receipt returned after recording.
 * Includes NAV used, units purchased, and how units
 * are split across goals based on allocation %.
 */
@Schema(description = "Instalment receipt with goal-wise unit split")
public class InstalmentReceiptDTO {

    @Schema(description = "Instalment record ID")
    private long id;

    @Schema(description = "SIP ID")
    private UUID sipId;

    @Schema(description = "Fund name")
    private String fundName;

    @Schema(description = "Instalment number e.g. 1, 2, 3...")
    private int instalmentNo;

    @Schema(description = "Date of instalment")
    private LocalDate instalmentDate;

    @Schema(description = "NAV used — fetched from AMFI automatically")
    private BigDecimal navValue;

    @Schema(description = "NAV date from AMFI")
    private LocalDate navDate;

    @Schema(description = "Amount invested this month")
    private BigDecimal amount;

    @Schema(description = "Total units purchased = amount / NAV")
    private BigDecimal totalUnitsPurchased;

    @Schema(description = "Status: recorded | skipped | adjusted")
    private String status;

    @Schema(description = "How units are split across goals")
    private List<GoalSplitDTO> goalSplits;

    @Schema(description = "Note — none if goals not assigned yet")
    private String note;

    @Schema(description = "When this instalment was recorded")
    private LocalDateTime createdAt;

    // ── nested DTO ────────────────────────────────────────────────────────────
    @Schema(description = "Goal-wise unit and amount split for this instalment")
    public static class GoalSplitDTO {
        private UUID goalId;
        private String goalName;
        private BigDecimal allocationPct;
        private BigDecimal unitsAllocated;
        private BigDecimal amountAllocated;

        public GoalSplitDTO() {}

        public GoalSplitDTO(UUID goalId, String goalName,
                             BigDecimal allocationPct,
                             BigDecimal unitsAllocated,
                             BigDecimal amountAllocated) {
            this.goalId          = goalId;
            this.goalName        = goalName;
            this.allocationPct   = allocationPct;
            this.unitsAllocated  = unitsAllocated;
            this.amountAllocated = amountAllocated;
        }

        public UUID getGoalId()              { return goalId; }
        public String getGoalName()          { return goalName; }
        public BigDecimal getAllocationPct()  { return allocationPct; }
        public BigDecimal getUnitsAllocated(){ return unitsAllocated; }
        public BigDecimal getAmountAllocated(){ return amountAllocated; }
    }

    // ── getters / setters ─────────────────────────────────────────────────────
    public long getId()                          { return id; }
    public void setId(long id)                   { this.id = id; }
    public UUID getSipId()                       { return sipId; }
    public void setSipId(UUID v)                 { this.sipId = v; }
    public String getFundName()                  { return fundName; }
    public void setFundName(String v)            { this.fundName = v; }
    public int getInstalmentNo()                 { return instalmentNo; }
    public void setInstalmentNo(int v)           { this.instalmentNo = v; }
    public LocalDate getInstalmentDate()         { return instalmentDate; }
    public void setInstalmentDate(LocalDate v)   { this.instalmentDate = v; }
    public BigDecimal getNavValue()              { return navValue; }
    public void setNavValue(BigDecimal v)        { this.navValue = v; }
    public LocalDate getNavDate()                { return navDate; }
    public void setNavDate(LocalDate v)          { this.navDate = v; }
    public BigDecimal getAmount()                { return amount; }
    public void setAmount(BigDecimal v)          { this.amount = v; }
    public BigDecimal getTotalUnitsPurchased()   { return totalUnitsPurchased; }
    public void setTotalUnitsPurchased(BigDecimal v){ this.totalUnitsPurchased = v; }
    public String getStatus()                    { return status; }
    public void setStatus(String v)              { this.status = v; }
    public List<GoalSplitDTO> getGoalSplits()   { return goalSplits; }
    public void setGoalSplits(List<GoalSplitDTO> v){ this.goalSplits = v; }
    public String getNote()                      { return note; }
    public void setNote(String v)                { this.note = v; }
    public LocalDateTime getCreatedAt()          { return createdAt; }
    public void setCreatedAt(LocalDateTime v)    { this.createdAt = v; }
}
