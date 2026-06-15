package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(description = "Portfolio allocation breakdown by fund type")
public class PortfolioAllocationDTO {

    @Schema(description = "Account ID")
    private UUID accountId;

    @Schema(description = "Total amount invested across all fund types")
    private BigDecimal totalInvested;

    @Schema(description = "Allocation per fund type — sorted by amount descending")
    private List<AllocationItemDTO> breakdown;

    public PortfolioAllocationDTO() {}

    public UUID getAccountId()                   { return accountId; }
    public void setAccountId(UUID v)             { this.accountId = v; }
    public BigDecimal getTotalInvested()         { return totalInvested; }
    public void setTotalInvested(BigDecimal v)   { this.totalInvested = v; }
    public List<AllocationItemDTO> getBreakdown()        { return breakdown; }
    public void setBreakdown(List<AllocationItemDTO> v)  { this.breakdown = v; }
}
