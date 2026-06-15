package com.gsips.gsips_api.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Generic active-toggle body — reused by:
 *   PUT /api/funds/{id}/active  →  FundService.setFundActive(...)
 */
public class SetActiveDTO {

    @NotNull(message = "active field is required.")
    private Boolean active;

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
