package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Request body for POST /api/sips
 *
 * accountId intentionally removed — set from JWT in SipController.
 * Client cannot pass or fake their account ID.
 */
@Schema(description = "Create SIP request — accountId is taken from your JWT token automatically")
public class CreateSipDTO {

    // accountId is NOT exposed to client — injected from JWT in controller
    @Schema(hidden = true)
    private UUID accountId;

    @Schema(description = "Fund ID from catalogue — leave null if using fundNameOverride")
    private UUID fundId;

    @Schema(description = "Fund name if not in catalogue e.g. 'HDFC Mid Cap - External'")
    private String fundNameOverride;

    @Schema(description = "Friendly name for this SIP. Example: My Retirement SIP, Kids Education")
    @Size(max = 100, message = "SIP name cannot exceed 100 characters.")
    private String sipName;

    @NotBlank(message = "SIP type is required.")
    @Pattern(regexp = "regular|step_up",
             message = "SIP type must be: regular or step_up.")
    @Schema(description = "regular or step_up")
    private String sipType;

    @NotNull(message = "Monthly amount is required.")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Monthly amount must be greater than 0.")
    @Schema(description = "Monthly investment amount in rupees e.g. 5000.00")
    private BigDecimal monthlyAmount;

//    @DecimalMin(value = "0.0", inclusive = false,
//                message = "Step-up percentage must be greater than 0.")
    @Schema(description = "Annual step-up % — required only when sipType is step_up")
    private BigDecimal stepUpPct;

    @Schema(description = "Existing units at onboarding — leave null for new SIP")
    private BigDecimal totalUnits;

    @Schema(description = "SIP start date — defaults to today if not provided")
    private LocalDate startDate;

    @Schema(description = "Duration in months — null means open-ended SIP")
    private Integer durationMonths;

    @Min(value = 1, message = "SIP debit date must be between 1 and 28.")
    @Max(value = 28, message = "SIP debit date must be between 1 and 28.")
    @Schema(description = "Monthly debit date 1-28 e.g. 5 means every 5th of the month")
    private int sipDay;

    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public UUID getFundId() { return fundId; }
    public void setFundId(UUID fundId) { this.fundId = fundId; }
    public String getSipName() { return sipName; }
    public void setSipName(String v) { this.sipName = v; }
    public String getFundNameOverride() { return fundNameOverride; }
    public void setFundNameOverride(String v) { this.fundNameOverride = v; }
    public String getSipType() { return sipType; }
    public void setSipType(String sipType) { this.sipType = sipType; }
    public BigDecimal getMonthlyAmount() { return monthlyAmount; }
    public void setMonthlyAmount(BigDecimal v) { this.monthlyAmount = v; }
    public BigDecimal getStepUpPct() { return stepUpPct; }
    public void setStepUpPct(BigDecimal v) { this.stepUpPct = v; }
    public BigDecimal getTotalUnits() { return totalUnits; }
    public void setTotalUnits(BigDecimal v) { this.totalUnits = v; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate v) { this.startDate = v; }
    public Integer getDurationMonths() { return durationMonths; }
    public void setDurationMonths(Integer v) { this.durationMonths = v; }
    public int getSipDay() { return sipDay; }
    public void setSipDay(int sipDay) { this.sipDay = sipDay; }
}
