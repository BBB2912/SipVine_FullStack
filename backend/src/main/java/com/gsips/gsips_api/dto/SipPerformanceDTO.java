package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Performance data for one SIP")
public class SipPerformanceDTO {

    @Schema(description = "SIP ID")
    private UUID sipId;

    @Schema(description = "Fund name — from AMFI catalogue or override name")
    private String fundName;

    @Schema(description = "SIP status: active | paused | completed | cancelled")
    private String status;

    @Schema(description = "Total amount invested in this SIP")
    private BigDecimal totalInvested;

    @Schema(description = "Current market value = units * latest NAV")
    private BigDecimal currentValue;

    @Schema(description = "Absolute return = currentValue - totalInvested")
    private BigDecimal absoluteReturn;

    @Schema(description = "Return percentage for this SIP")
    private BigDecimal returnPct;

    @Schema(description = "Total units accumulated in this SIP")
    private BigDecimal totalUnits;

    public SipPerformanceDTO() {}

    public UUID getSipId()                        { return sipId; }
    public void setSipId(UUID v)                  { this.sipId = v; }
    public String getFundName()                   { return fundName; }
    public void setFundName(String v)             { this.fundName = v; }
    public String getStatus()                     { return status; }
    public void setStatus(String v)               { this.status = v; }
    public BigDecimal getTotalInvested()          { return totalInvested; }
    public void setTotalInvested(BigDecimal v)    { this.totalInvested = v; }
    public BigDecimal getCurrentValue()           { return currentValue; }
    public void setCurrentValue(BigDecimal v)     { this.currentValue = v; }
    public BigDecimal getAbsoluteReturn()         { return absoluteReturn; }
    public void setAbsoluteReturn(BigDecimal v)   { this.absoluteReturn = v; }
    public BigDecimal getReturnPct()              { return returnPct; }
    public void setReturnPct(BigDecimal v)        { this.returnPct = v; }
    public BigDecimal getTotalUnits()             { return totalUnits; }
    public void setTotalUnits(BigDecimal v)       { this.totalUnits = v; }
}
