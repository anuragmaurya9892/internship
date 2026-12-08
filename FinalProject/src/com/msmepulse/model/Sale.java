package com.msmepulse.model;

import com.msmepulse.util.DateUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Sale {
    private long id;
    private long businessId;
    private String saleNumber;
    private LocalDateTime saleDate;
    private BigDecimal subtotal;
    private BigDecimal totalAmount;
    private String status;
    private long createdBy;
    private String createdByName;
    private LocalDateTime createdAt;
    private int itemCount;
    private List<SaleItem> items = new ArrayList<>();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getBusinessId() { return businessId; }
    public void setBusinessId(long businessId) { this.businessId = businessId; }

    public String getSaleNumber() { return saleNumber; }
    public void setSaleNumber(String saleNumber) { this.saleNumber = saleNumber; }

    public LocalDateTime getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDateTime saleDate) { this.saleDate = saleDate; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedBy() { return createdBy; }
    public void setCreatedBy(long createdBy) { this.createdBy = createdBy; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }

    public List<SaleItem> getItems() { return items; }
    public void setItems(List<SaleItem> items) { this.items = items != null ? items : new ArrayList<>(); }

    public BigDecimal getTotalCost() {
        return items.stream()
                .map(SaleItem::getLineCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getEstimatedGrossProfit() {
        if (totalAmount == null) return BigDecimal.ZERO;
        return totalAmount.subtract(getTotalCost());
    }

    public String getFormattedSaleDate() { return DateUtil.formatDateTime(saleDate); }
}
