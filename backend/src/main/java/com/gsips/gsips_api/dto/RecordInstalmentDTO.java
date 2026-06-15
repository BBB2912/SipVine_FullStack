package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request body for POST /api/sips/{sipId}/instalments
 *
 * Minimum required: instalmentDate only.
 *
 * navValue  — leave EMPTY for catalogue funds (auto-fetched from AMFI)
 *           — required ONLY for external funds not in catalogue
 * amount    — leave EMPTY to use SIP's default monthly amount
 * status    — defaults to "recorded"
 * note      — optional
 */
@Schema(description = "Record a monthly instalment — only instalmentDate is required for catalogue funds")
public class RecordInstalmentDTO {

    @Schema(
        description = "NAV value — LEAVE EMPTY for funds in catalogue (fetched from AMFI automatically). " +
                      "Provide only for external funds not in the AMFI catalogue.",
        example = "95.4200",
        nullable = true
    )
    @DecimalMin(value = "0.0", inclusive = false,
                message = "NAV must be greater than 0 if provided.")
    private BigDecimal navValue;

    @Schema(
        description = "Amount to invest. Leave empty to use SIP monthly amount.",
        example = "5000.00",
        nullable = true
    )
    @DecimalMin(value = "0.0", inclusive = false,
                message = "Amount must be greater than 0 if provided.")
    private BigDecimal amount;

    @NotNull(message = "Instalment date is required. Format: YYYY-MM-DD")
    @Schema(description = "Date of instalment e.g. 2026-05-31", example = "2026-05-31")
    private LocalDate instalmentDate;

    @Pattern(regexp = "recorded|skipped|adjusted",
             message = "Status must be: recorded, skipped, or adjusted.")
    @Schema(description = "Status — defaults to recorded", example = "recorded")
    private String status = "recorded";

    @Schema(description = "Optional note", nullable = true)
    private String note;

    public BigDecimal getNavValue()            { return navValue; }
    public void setNavValue(BigDecimal v)      { this.navValue = v; }
    public BigDecimal getAmount()              { return amount; }
    public void setAmount(BigDecimal v)        { this.amount = v; }
    public LocalDate getInstalmentDate()       { return instalmentDate; }
    public void setInstalmentDate(LocalDate v) { this.instalmentDate = v; }
    public String getStatus()                  { return status; }
    public void setStatus(String v)            { this.status = v; }
    public String getNote()                    { return note; }
    public void setNote(String v)              { this.note = v; }
}
