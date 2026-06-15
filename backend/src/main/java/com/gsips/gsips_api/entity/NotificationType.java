package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification_types")
public class NotificationType {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;    // SIP_INSTALMENT | GOAL_ON_TRACK | GOAL_BEHIND | POST_LIKED | POST_COMMENTED | TICKET_UPDATED | TICKET_RESOLVED

    @Column(nullable = false)
    private String label;

    @Column(length = 50)
    private String icon;    // nullable

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public NotificationType() {}

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
