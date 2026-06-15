package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "sip_nav_log")
public class SipNavLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "sip_id", nullable = false)
    private UUID sipId;

    @Column(name = "instalment_no", nullable = false)
    private int instalmentNo;

    @Column(name = "instalment_date", nullable = false)
    private LocalDate instalmentDate;

    @Column(name = "nav_value", nullable = false, precision = 15, scale = 4)
    private BigDecimal navValue;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "total_units_purchased", nullable = false, precision = 15, scale = 6)
    private BigDecimal totalUnitsPurchased;

    @Column(nullable = false, length = 20)
    private String status = "recorded"; // recorded | skipped | adjusted

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public SipNavLog() {}

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public UUID getSipId() { return sipId; }
    public void setSipId(UUID sipId) { this.sipId = sipId; }
    public int getInstalmentNo() { return instalmentNo; }
    public void setInstalmentNo(int instalmentNo) { this.instalmentNo = instalmentNo; }
    public LocalDate getInstalmentDate() { return instalmentDate; }
    public void setInstalmentDate(LocalDate instalmentDate) { this.instalmentDate = instalmentDate; }
    public BigDecimal getNavValue() { return navValue; }
    public void setNavValue(BigDecimal navValue) { this.navValue = navValue; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getTotalUnitsPurchased() { return totalUnitsPurchased; }
    public void setTotalUnitsPurchased(BigDecimal totalUnitsPurchased) { this.totalUnitsPurchased = totalUnitsPurchased; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    // Derived helper — kept from original
    public BigDecimal unitsForGoal(BigDecimal goalAllocationPct) {
        if (totalUnitsPurchased == null || goalAllocationPct == null) return BigDecimal.ZERO;
        return totalUnitsPurchased.multiply(goalAllocationPct)
                .divide(new BigDecimal("100"), 6, java.math.RoundingMode.HALF_UP);
    }
}
