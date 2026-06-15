package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "sips")
public class Sip {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "fund_id")
    private UUID fundId;                // nullable

    @Column(name = "fund_name_override")
    private String fundNameOverride;

    @Column(name = "sip_name", length = 100)
    private String sipName;    // nullable — used when fund not in catalogue

    @Column(name = "sip_type", nullable = false, length = 20)
    private String sipType = "regular"; // regular | step_up

    @Column(name = "monthly_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyAmount;

    @Column(name = "step_up_pct", precision = 5, scale = 2)
    private BigDecimal stepUpPct;       // nullable — required only for step_up

    @Column(name = "total_units", precision = 15, scale = 6)
    private BigDecimal totalUnits = BigDecimal.ZERO;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "duration_months")
    private Integer durationMonths;     // nullable

    @Column(name = "sip_day", nullable = false)
    private int sipDay;                 // 1-28

    @Column(nullable = false, length = 20)
    private String status = "active";   // active | paused | completed | cancelled

    @Version
    @Column(name = "row_version", nullable = false)
    private int rowVersion = 0;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public Sip() {}

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); updatedAt = LocalDateTime.now(); }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public UUID getFundId() { return fundId; }
    public void setFundId(UUID fundId) { this.fundId = fundId; }
    public String getSipName() { return sipName; }
    public void setSipName(String v) { this.sipName = v; }
    public String getFundNameOverride() { return fundNameOverride; }
    public void setFundNameOverride(String fundNameOverride) { this.fundNameOverride = fundNameOverride; }
    public String getSipType() { return sipType; }
    public void setSipType(String sipType) { this.sipType = sipType; }
    public BigDecimal getMonthlyAmount() { return monthlyAmount; }
    public void setMonthlyAmount(BigDecimal monthlyAmount) { this.monthlyAmount = monthlyAmount; }
    public BigDecimal getStepUpPct() { return stepUpPct; }
    public void setStepUpPct(BigDecimal stepUpPct) { this.stepUpPct = stepUpPct; }
    public BigDecimal getTotalUnits() { return totalUnits; }
    public void setTotalUnits(BigDecimal totalUnits) { this.totalUnits = totalUnits; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public Integer getDurationMonths() { return durationMonths; }
    public void setDurationMonths(Integer durationMonths) { this.durationMonths = durationMonths; }
    public int getSipDay() { return sipDay; }
    public void setSipDay(int sipDay) { this.sipDay = sipDay; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getRowVersion() { return rowVersion; }
    public void setRowVersion(int rowVersion) { this.rowVersion = rowVersion; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
