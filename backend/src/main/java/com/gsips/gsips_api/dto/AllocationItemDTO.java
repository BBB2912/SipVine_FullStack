package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Allocation for one fund type")
public class AllocationItemDTO {

    @Schema(description = "Fund type: equity | debt | hybrid | index | elss | liquid")
    private String fundType;

    @Schema(description = "Total amount invested in this fund type")
    private BigDecimal amountInvested;

    @Schema(description = "Percentage of total portfolio in this fund type")
    private BigDecimal percentage;

    public AllocationItemDTO() {}

    public AllocationItemDTO(String fundType, BigDecimal amountInvested, BigDecimal percentage) {
        this.fundType       = fundType;
        this.amountInvested = amountInvested;
        this.percentage     = percentage;
    }

    public String getFundType()                    { return fundType; }
    public void setFundType(String v)              { this.fundType = v; }
    public BigDecimal getAmountInvested()          { return amountInvested; }
    public void setAmountInvested(BigDecimal v)    { this.amountInvested = v; }
    public BigDecimal getPercentage()              { return percentage; }
    public void setPercentage(BigDecimal v)        { this.percentage = v; }
}
