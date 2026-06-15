package com.gsips.gsips_api.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ticket_messages")
public class TicketMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "ticket_id", nullable = false)
    private UUID ticketId;

    @Column(name = "sender_type", nullable = false, length = 20)
    private String senderType;  // user | admin | system

    @Column(name = "sender_id", nullable = false)
    private UUID senderId;      // FK -> accounts(id)

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "is_internal", nullable = false)
    private boolean isInternal = false; // true = admin-only note

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public TicketMessage() {}

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public UUID getTicketId() { return ticketId; }
    public void setTicketId(UUID ticketId) { this.ticketId = ticketId; }
    public String getSenderType() { return senderType; }
    public void setSenderType(String senderType) { this.senderType = senderType; }
    public UUID getSenderId() { return senderId; }
    public void setSenderId(UUID senderId) { this.senderId = senderId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isInternal() { return isInternal; }
    public void setInternal(boolean internal) { isInternal = internal; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
