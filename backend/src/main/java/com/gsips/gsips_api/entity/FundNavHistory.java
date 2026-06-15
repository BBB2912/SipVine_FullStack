package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Stores historical NAV values for each fund — one row per fund per business day.
 *
 * Why this table is needed:
 *   funds table stores ONLY today's NAV (current_nav).
 *   To calculate daily gain/loss we need yesterday's NAV.
 *   To calculate monthly gain/loss we need month-start NAV.
 *   To show NAV chart we need all historical values.
 *
 * Populated by:
 *   SipScheduler.updateAllFundNavs() at 11 PM nightly.
 *   Each time a new NAV is fetched, one row is inserted here.
 *
 * Usage:
 *   Daily gain/loss   = goalUnits × (todayNav   - yesterdayNav)
 *   Monthly gain/loss = goalUnits × (todayNav   - monthStartNav)
 *   NAV chart         = all rows for a fund ordered by navDate
 */
@Entity
@Table(
    name = "fund_nav_history",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_fund_nav_date",
        columnNames = { "fund_id", "nav_date" }
    ),
    indexes = {
        @Index(name = "idx_nav_history_fund_date",
               columnList = "fund_id, nav_date DESC")
    }
)
public class FundNavHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "fund_id", nullable = false)
    private UUID fundId;

    /**
     * The business date this NAV is valid for.
     * This is AMFI's published date — not the fetch date.
     * On weekends this will be Friday's date.
     */
    @Column(name = "nav_date", nullable = false)
    private LocalDate navDate;

    @Column(name = "nav_value", nullable = false, precision = 15, scale = 4)
    private BigDecimal navValue;

    /** System timestamp when this record was inserted */
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public FundNavHistory() {}

    public FundNavHistory(UUID fundId, LocalDate navDate, BigDecimal navValue) {
        this.fundId   = fundId;
        this.navDate  = navDate;
        this.navValue = navValue;
    }

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public long getId()                        { return id; }
    public UUID getFundId()                    { return fundId; }
    public void setFundId(UUID v)              { this.fundId = v; }
    public LocalDate getNavDate()              { return navDate; }
    public void setNavDate(LocalDate v)        { this.navDate = v; }
    public BigDecimal getNavValue()            { return navValue; }
    public void setNavValue(BigDecimal v)      { this.navValue = v; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
}
