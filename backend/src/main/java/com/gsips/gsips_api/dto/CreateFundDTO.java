package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request body for POST /api/funds
 * Maps to FundService.createFund(...)
 */
public class CreateFundDTO {

    @NotBlank(message = "AMFI scheme code is required.")
    @Size(max = 20, message = "AMFI scheme code must be 20 characters or less.")
    private String amfiSchemeCode;

    @NotBlank(message = "Scheme name is required.")
    private String amfiSchemeName;

    private String isinGrowth;
    private String amcName;

    @NotBlank(message = "Fund type is required.")
    @Pattern(regexp = "equity|debt|hybrid|index|elss|liquid",
             message = "Fund type must be one of: equity, debt, hybrid, index, elss, liquid.")
    private String fundType;

    @DecimalMin(value = "0.0", inclusive = false,
                message = "NAV must be greater than 0.")
    private BigDecimal currentNav;

    private LocalDate currentNavDate;

    public String getAmfiSchemeCode() { return amfiSchemeCode; }
    public void setAmfiSchemeCode(String amfiSchemeCode) { this.amfiSchemeCode = amfiSchemeCode; }
    public String getAmfiSchemeName() { return amfiSchemeName; }
    public void setAmfiSchemeName(String amfiSchemeName) { this.amfiSchemeName = amfiSchemeName; }
    public String getIsinGrowth() { return isinGrowth; }
    public void setIsinGrowth(String isinGrowth) { this.isinGrowth = isinGrowth; }
    public String getAmcName() { return amcName; }
    public void setAmcName(String amcName) { this.amcName = amcName; }
    public String getFundType() { return fundType; }
    public void setFundType(String fundType) { this.fundType = fundType; }
    public BigDecimal getCurrentNav() { return currentNav; }
    public void setCurrentNav(BigDecimal currentNav) { this.currentNav = currentNav; }
    public LocalDate getCurrentNavDate() { return currentNavDate; }
    public void setCurrentNavDate(LocalDate currentNavDate) { this.currentNavDate = currentNavDate; }
}
