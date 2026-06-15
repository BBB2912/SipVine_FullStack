package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "invested_amt", precision = 15, scale = 2)
    private BigDecimal investedAmt;

    @Column(name = "current_amt", precision = 15, scale = 2)
    private BigDecimal currentAmt;

    @Column(name = "xirr_pct", precision = 7, scale = 4)
    private BigDecimal xirrPct;

    @Column(name = "duration_months")
    private Integer durationMonths;

    /**
     * Hashtags entered by investor — stored as comma-separated string.
     * Example: "#sipjourney,#mutualfunds,#longterminvesting"
     * Investor types these freely — not admin-controlled categories.
     */
    @Column(name = "tags", length = 500)
    private String tags;

    @Column(nullable = false, length = 20)
    private String status = "active";

    @Column(name = "like_count", nullable = false)
    private int likeCount = 0;

    @Column(name = "comment_count", nullable = false)
    private int commentCount = 0;

    @Column(name = "share_count", nullable = false)
    private int shareCount = 0;

    @Column(name = "report_count", nullable = false)
    private int reportCount = 0;

    @Version
    @Column(name = "row_version", nullable = false)
    private int rowVersion = 0;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public Post() {}

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId()                         { return id; }
    public void setId(UUID id)                  { this.id = id; }
    public UUID getAccountId()                  { return accountId; }
    public void setAccountId(UUID v)            { this.accountId = v; }
    public String getTitle()                    { return title; }
    public void setTitle(String v)              { this.title = v; }
    public String getContent()                  { return content; }
    public void setContent(String v)            { this.content = v; }
    public BigDecimal getInvestedAmt()          { return investedAmt; }
    public void setInvestedAmt(BigDecimal v)    { this.investedAmt = v; }
    public BigDecimal getCurrentAmt()           { return currentAmt; }
    public void setCurrentAmt(BigDecimal v)     { this.currentAmt = v; }
    public BigDecimal getXirrPct()              { return xirrPct; }
    public void setXirrPct(BigDecimal v)        { this.xirrPct = v; }
    public Integer getDurationMonths()          { return durationMonths; }
    public void setDurationMonths(Integer v)    { this.durationMonths = v; }
    public String getTags()                     { return tags; }
    public void setTags(String v)               { this.tags = v; }
    public String getStatus()                   { return status; }
    public void setStatus(String v)             { this.status = v; }
    public int getLikeCount()                   { return likeCount; }
    public void setLikeCount(int v)             { this.likeCount = v; }
    public int getCommentCount()                { return commentCount; }
    public void setCommentCount(int v)          { this.commentCount = v; }
    public int getShareCount()                  { return shareCount; }
    public void setShareCount(int v)            { this.shareCount = v; }
    public int getReportCount()                 { return reportCount; }
    public void setReportCount(int v)           { this.reportCount = v; }
    public int getRowVersion()                  { return rowVersion; }
    public void setRowVersion(int v)            { this.rowVersion = v; }
    public LocalDateTime getCreatedAt()         { return createdAt; }
    public LocalDateTime getUpdatedAt()         { return updatedAt; }
    public LocalDateTime getDeletedAt()         { return deletedAt; }
    public void setDeletedAt(LocalDateTime v)   { this.deletedAt = v; }
}
