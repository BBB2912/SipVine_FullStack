package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Mutual fund in the GSIPS catalogue.
 *
 * NAV fields:
 *   currentNav         — latest NAV value from AMFI
 *   currentNavDate     — the date AMFI published this NAV (NOT the fetch date)
 *                        e.g. if fetched on Saturday, this will be Friday's date
 *   navLastFetchedAt   — when we last called AMFI API (system timestamp)
 *   navFetchFailed     — true if the last nightly scheduler fetch failed
 *   navFetchError      — error message from last failed fetch (for admin monitoring)
 *
 * The distinction between currentNavDate and navLastFetchedAt is critical:
 *   currentNavDate   = when AMFI says the NAV is valid (business day)
 *   navLastFetchedAt = when our system last called AMFI (any day)
 */
@Entity
@Table(name = "funds")
public class Fund {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "amfi_scheme_code", nullable = false, unique = true, length = 20)
    private String amfiSchemeCode;

    @Column(name = "amfi_scheme_name", nullable = false)
    private String amfiSchemeName;

    @Column(name = "isin_growth", length = 20)
    private String isinGrowth;

    @Column(name = "amc_name")
    private String amcName;

    @Column(name = "fund_type", nullable = false, length = 20)
    private String fundType;

    // ── NAV fields ────────────────────────────────────────────────────────────

    @Column(name = "current_nav", precision = 15, scale = 4)
    private BigDecimal currentNav;

    /**
     * Date the NAV was published by AMFI — comes from AMFI response data[0].date
     * This is a BUSINESS DATE — will be Friday's date even if fetched on Saturday.
     * Consumers should display this date to investors as "NAV as of <date>"
     */
    @Column(name = "current_nav_date")
    private LocalDate currentNavDate;

    /**
     * Timestamp when we last successfully called AMFI API.
     * Different from currentNavDate — this is our system's fetch time.
     * Used by admin to monitor freshness of NAV data.
     */
    @Column(name = "nav_last_fetched_at")
    private LocalDateTime navLastFetchedAt;

    /**
     * True if the nightly NAV scheduler failed to fetch NAV for this fund.
     * Admin can check this to identify funds with stale NAV data.
     */
    @Column(name = "nav_fetch_failed", nullable = false)
    private boolean navFetchFailed = false;

    /**
     * Error message from last failed NAV fetch.
     * Helps admin diagnose why a fund's NAV was not updated.
     */
    @Column(name = "nav_fetch_error", length = 500)
    private String navFetchError;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Fund() {}

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ── Getters and Setters ───────────────────────────────────────────────────

    public UUID getId()                            { return id; }
    public void setId(UUID id)                     { this.id = id; }
    public String getAmfiSchemeCode()              { return amfiSchemeCode; }
    public void setAmfiSchemeCode(String v)        { this.amfiSchemeCode = v; }
    public String getAmfiSchemeName()              { return amfiSchemeName; }
    public void setAmfiSchemeName(String v)        { this.amfiSchemeName = v; }
    public String getIsinGrowth()                  { return isinGrowth; }
    public void setIsinGrowth(String v)            { this.isinGrowth = v; }
    public String getAmcName()                     { return amcName; }
    public void setAmcName(String v)               { this.amcName = v; }
    public String getFundType()                    { return fundType; }
    public void setFundType(String v)              { this.fundType = v; }
    public BigDecimal getCurrentNav()              { return currentNav; }
    public void setCurrentNav(BigDecimal v)        { this.currentNav = v; }
    public LocalDate getCurrentNavDate()           { return currentNavDate; }
    public void setCurrentNavDate(LocalDate v)     { this.currentNavDate = v; }
    public LocalDateTime getNavLastFetchedAt()     { return navLastFetchedAt; }
    public void setNavLastFetchedAt(LocalDateTime v){ this.navLastFetchedAt = v; }
    public boolean isNavFetchFailed()              { return navFetchFailed; }
    public void setNavFetchFailed(boolean v)       { this.navFetchFailed = v; }
    public String getNavFetchError()               { return navFetchError; }
    public void setNavFetchError(String v)         { this.navFetchError = v; }
    public boolean isActive()                      { return isActive; }
    public void setActive(boolean v)               { this.isActive = v; }
    public LocalDateTime getCreatedAt()            { return createdAt; }
    public LocalDateTime getUpdatedAt()            { return updatedAt; }
}
