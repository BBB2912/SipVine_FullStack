package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request body for PUT /api/funds/{id}/nav
 * Maps to FundService.updateNav(...)
 */
public class UpdateNavDTO {

    @NotNull(message = "NAV is required.")
    @DecimalMin(value = "0.0", inclusive = false,
                message = "NAV must be greater than 0.")
    private BigDecimal nav;

    // null → service defaults to today
    private LocalDate navDate;

    public BigDecimal getNav() { return nav; }
    public void setNav(BigDecimal nav) { this.nav = nav; }
    public LocalDate getNavDate() { return navDate; }
    public void setNavDate(LocalDate navDate) { this.navDate = navDate; }
}
