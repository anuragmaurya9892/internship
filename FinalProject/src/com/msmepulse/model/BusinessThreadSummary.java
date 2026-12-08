package com.msmepulse.model;

import com.msmepulse.util.DateUtil;

import java.time.LocalDateTime;

public class BusinessThreadSummary {
    private long businessId;
    private String businessName;
    private String businessStatus;
    private String ownerName;
    private String ownerEmail;
    private int totalMessages;
    private int unreadFromOwner;
    private LocalDateTime lastMessageAt;

    public long getBusinessId() {
        return businessId;
    }

    public void setBusinessId(long businessId) {
        this.businessId = businessId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getBusinessStatus() {
        return businessStatus;
    }

    public void setBusinessStatus(String businessStatus) {
        this.businessStatus = businessStatus;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getOwnerEmail() {
        return ownerEmail;
    }

    public void setOwnerEmail(String ownerEmail) {
        this.ownerEmail = ownerEmail;
    }

    public int getTotalMessages() {
        return totalMessages;
    }

    public void setTotalMessages(int totalMessages) {
        this.totalMessages = totalMessages;
    }

    public int getUnreadFromOwner() {
        return unreadFromOwner;
    }

    public void setUnreadFromOwner(int unreadFromOwner) {
        this.unreadFromOwner = unreadFromOwner;
    }

    public LocalDateTime getLastMessageAt() {
        return lastMessageAt;
    }

    public void setLastMessageAt(LocalDateTime lastMessageAt) {
        this.lastMessageAt = lastMessageAt;
    }

    public String getFormattedLastMessageAt() {
        return DateUtil.formatDateTime(lastMessageAt);
    }
}
