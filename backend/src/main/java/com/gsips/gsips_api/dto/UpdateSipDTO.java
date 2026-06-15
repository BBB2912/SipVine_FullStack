package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * Request body for PUT /api/sips/{id}
 *
 * Investor can update:
 *   monthlyAmount  — increase or decrease SIP amount
 *   sipDay         — change debit date (1 to 28)
 *   durationMonths — extend or shorten duration
 *   stepUpPct      — change step-up percentage
 *
 * Cannot update:
 *   fundId    — fund is fixed at creation
 *   sipType   — regular/step_up fixed at creation
 *   status    — use /pause /resume /cancel endpoints
 *   accountId — never changeable
 */
@Schema(description = "Update SIP — investor can change amount, day, duration")
public class UpdateSipDTO {

    @Schema(description = "Updated friendly name for this SIP")
    @Size(max = 100, message = "SIP name cannot exceed 100 characters.")
    private String sipName;

        @DecimalMin(value = "0.01", message = "Monthly amount must be greater than 0.")
    @Schema(description = "New monthly SIP amount. Example: 7500")
    private BigDecimal monthlyAmount;

    @Min(value = 1, message = "SIP day must be between 1 and 28.")
    @Max(value = 28, message = "SIP day must be between 1 and 28.")
    @Schema(description = "New SIP debit day (1-28). Example: 10")
    private Integer sipDay;

    @Min(value = 1, message = "Duration must be at least 1 month.")
    @Schema(description = "New duration in months. Example: 24")
    private Integer durationMonths;

    @DecimalMin(value = "0.01",
                message = "Step-up percentage must be greater than 0.")
    @Schema(description = "New step-up percentage — only for step_up SIPs. Example: 12.5")
    private BigDecimal stepUpPct;

    public String getSipName() { return sipName; }
    public void setSipName(String v) { this.sipName = v; }
    public BigDecimal getMonthlyAmount()         { return monthlyAmount; }
    public void setMonthlyAmount(BigDecimal v)   { this.monthlyAmount = v; }
    public Integer getSipDay()                   { return sipDay; }
    public void setSipDay(Integer v)             { this.sipDay = v; }
    public Integer getDurationMonths()           { return durationMonths; }
    public void setDurationMonths(Integer v)     { this.durationMonths = v; }
    public BigDecimal getStepUpPct()             { return stepUpPct; }
    public void setStepUpPct(BigDecimal v)       { this.stepUpPct = v; }
}
