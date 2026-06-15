package com.gsips.gsips_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Create post — accountId taken from JWT automatically")
public class CreatePostDTO {

    @Schema(hidden = true)
    private UUID accountId;

    @Schema(description = "Optional post title")
    private String title;

    @NotBlank(message = "Content is required.")
    @Schema(description = "Post content — your SIP journey story")
    private String content;

    @Schema(description = "Hashtags — comma separated. Example: #sipjourney,#mutualfunds")
    private String tags;

    @DecimalMin(value = "0.0", inclusive = false,
                message = "Invested amount must be greater than 0.")
    @Schema(description = "Total amount invested — optional")
    private BigDecimal investedAmt;

    @DecimalMin(value = "0.0", inclusive = false,
                message = "Current amount must be greater than 0.")
    @Schema(description = "Current value of investment — optional")
    private BigDecimal currentAmt;

    @Schema(description = "XIRR return percentage — optional")
    private BigDecimal xirrPct;

    @Min(value = 1, message = "Duration must be at least 1 month.")
    @Schema(description = "Investment duration in months — optional")
    private Integer durationMonths;

    public UUID getAccountId()              { return accountId; }
    public void setAccountId(UUID v)        { this.accountId = v; }
    public String getTitle()                { return title; }
    public void setTitle(String v)          { this.title = v; }
    public String getContent()              { return content; }
    public void setContent(String v)        { this.content = v; }
    public String getTags()                 { return tags; }
    public void setTags(String v)           { this.tags = v; }
    public BigDecimal getInvestedAmt()      { return investedAmt; }
    public void setInvestedAmt(BigDecimal v){ this.investedAmt = v; }
    public BigDecimal getCurrentAmt()       { return currentAmt; }
    public void setCurrentAmt(BigDecimal v) { this.currentAmt = v; }
    public BigDecimal getXirrPct()          { return xirrPct; }
    public void setXirrPct(BigDecimal v)    { this.xirrPct = v; }
    public Integer getDurationMonths()      { return durationMonths; }
    public void setDurationMonths(Integer v){ this.durationMonths = v; }
}
