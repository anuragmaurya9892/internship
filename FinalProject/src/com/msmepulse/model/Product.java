package com.msmepulse.model;

import com.msmepulse.util.DateUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Product {
    private long id;
    private long businessId;
    private Long categoryId;
    private String categoryName;
    private String name;
    private String sku;
    private String description;
    private BigDecimal purchasePrice;
    private BigDecimal sellingPrice;
    private int stockQuantity;
    private int minimumStock;
    private boolean active;
    private LocalDateTime createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getBusinessId() { return businessId; }
    public void setBusinessId(long businessId) { this.businessId = businessId; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }

    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }

    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }

    public int getMinimumStock() { return minimumStock; }
    public void setMinimumStock(int minimumStock) { this.minimumStock = minimumStock; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isLowStock() {
        return active && stockQuantity <= minimumStock;
    }

    public boolean isOutOfStock() {
        return active && stockQuantity == 0;
    }

    public BigDecimal getStockValueCost() {
        if (purchasePrice == null) return BigDecimal.ZERO;
        return purchasePrice.multiply(BigDecimal.valueOf(stockQuantity));
    }

    public BigDecimal getStockValueSelling() {
        if (sellingPrice == null) return BigDecimal.ZERO;
        return sellingPrice.multiply(BigDecimal.valueOf(stockQuantity));
    }

    public String getFormattedCreatedAt() { return DateUtil.formatDateTime(createdAt); }
}
