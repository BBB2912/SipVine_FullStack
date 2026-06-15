package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Portfolio summary — total invested, current value and SIP counts")
public class PortfolioSummaryDTO {

    @Schema(description = "Account ID")
    private UUID accountId;

    @Schema(description = "Total amount invested across all SIPs in rupees")
    private BigDecimal totalInvested;

    @Schema(description = "Current market value = total units * latest NAV")
    private BigDecimal currentValue;

    @Schema(description = "Gain or loss in rupees (currentValue - totalInvested)")
    private BigDecimal absoluteReturn;

    @Schema(description = "Return percentage (can be negative if loss)")
    private BigDecimal returnPct;

    @Schema(description = "Total fund units accumulated across all SIPs")
    private BigDecimal totalUnits;

    @Schema(description = "SIP count breakdown by status")
    private SipCountDTO sipCounts;

    public PortfolioSummaryDTO() {}

    public UUID getAccountId()          { return accountId; }
    public void setAccountId(UUID v)    { this.accountId = v; }
    public BigDecimal getTotalInvested()         { return totalInvested; }
    public void setTotalInvested(BigDecimal v)   { this.totalInvested = v; }
    public BigDecimal getCurrentValue()          { return currentValue; }
    public void setCurrentValue(BigDecimal v)    { this.currentValue = v; }
    public BigDecimal getAbsoluteReturn()        { return absoluteReturn; }
    public void setAbsoluteReturn(BigDecimal v)  { this.absoluteReturn = v; }
    public BigDecimal getReturnPct()             { return returnPct; }
    public void setReturnPct(BigDecimal v)       { this.returnPct = v; }
    public BigDecimal getTotalUnits()            { return totalUnits; }
    public void setTotalUnits(BigDecimal v)      { this.totalUnits = v; }
    public SipCountDTO getSipCounts()            { return sipCounts; }
    public void setSipCounts(SipCountDTO v)      { this.sipCounts = v; }
}
