package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Portfolio performance — overall return and per-SIP breakdown")
public class PortfolioPerformanceDTO {

    @Schema(description = "Account ID")
    private UUID accountId;

    @Schema(description = "Total amount invested across all SIPs")
    private BigDecimal totalInvested;

    @Schema(description = "Total current market value")
    private BigDecimal currentValue;

    @Schema(description = "Overall absolute return in rupees")
    private BigDecimal absoluteReturn;

    @Schema(description = "Overall return percentage")
    private BigDecimal returnPct;

    @Schema(description = "Per-SIP performance breakdown")
    private List<SipPerformanceDTO> sips;

    public PortfolioPerformanceDTO() {}

    public UUID getAccountId()                         { return accountId; }
    public void setAccountId(UUID v)                   { this.accountId = v; }
    public BigDecimal getTotalInvested()               { return totalInvested; }
    public void setTotalInvested(BigDecimal v)         { this.totalInvested = v; }
    public BigDecimal getCurrentValue()                { return currentValue; }
    public void setCurrentValue(BigDecimal v)          { this.currentValue = v; }
    public BigDecimal getAbsoluteReturn()              { return absoluteReturn; }
    public void setAbsoluteReturn(BigDecimal v)        { this.absoluteReturn = v; }
    public BigDecimal getReturnPct()                   { return returnPct; }
    public void setReturnPct(BigDecimal v)             { this.returnPct = v; }
    public List<SipPerformanceDTO> getSips()           { return sips; }
    public void setSips(List<SipPerformanceDTO> v)     { this.sips = v; }
}
