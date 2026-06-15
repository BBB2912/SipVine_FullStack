package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;

/**
 * Request body for PUT /api/posts/{id}
 *
 * Investor can edit:
 *   title, content, tags, investedAmt, currentAmt, xirrPct, durationMonths
 *
 * Cannot edit:
 *   status    — use PUT /api/posts/{id}/status (moderator only)
 *   accountId — never changeable
 *
 * Only provide fields you want to change — others stay unchanged.
 */
@Schema(description = "Edit post — only provide fields you want to change")
public class UpdatePostDTO {

    @Schema(description = "Updated title")
    private String title;

    @Schema(description = "Updated content")
    private String content;

    @Schema(description = "Updated hashtags — comma separated. Example: #sipjourney,#mutualfunds")
    private String tags;

    @DecimalMin(value = "0.01", message = "Invested amount must be greater than 0.")
    @Schema(description = "Updated invested amount")
    private BigDecimal investedAmt;

    @DecimalMin(value = "0.01", message = "Current amount must be greater than 0.")
    @Schema(description = "Updated current value")
    private BigDecimal currentAmt;

    @Schema(description = "Updated XIRR percentage")
    private BigDecimal xirrPct;

    @Min(value = 1, message = "Duration must be at least 1 month.")
    @Schema(description = "Updated duration in months")
    private Integer durationMonths;

    public String getTitle()                 { return title; }
    public void setTitle(String v)           { this.title = v; }
    public String getContent()               { return content; }
    public void setContent(String v)         { this.content = v; }
    public String getTags()                  { return tags; }
    public void setTags(String v)            { this.tags = v; }
    public BigDecimal getInvestedAmt()       { return investedAmt; }
    public void setInvestedAmt(BigDecimal v) { this.investedAmt = v; }
    public BigDecimal getCurrentAmt()        { return currentAmt; }
    public void setCurrentAmt(BigDecimal v)  { this.currentAmt = v; }
    public BigDecimal getXirrPct()           { return xirrPct; }
    public void setXirrPct(BigDecimal v)     { this.xirrPct = v; }
    public Integer getDurationMonths()       { return durationMonths; }
    public void setDurationMonths(Integer v) { this.durationMonths = v; }
}
