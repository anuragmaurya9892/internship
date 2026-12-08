package com.msmepulse.model;

import com.msmepulse.util.DateUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SupplierPriceComparison {
    private long productId;
    private String productName;
    private String productSku;
    private long supplierId;
    private String supplierName;
    private BigDecimal minUnitCost;
    private BigDecimal maxUnitCost;
    private BigDecimal avgUnitCost;
    private BigDecimal latestUnitCost;
    private BigDecimal previousUnitCost;
    private int purchaseCount;
    private LocalDateTime lastPurchaseDate;

    public long getProductId() { return productId; }
    public void setProductId(long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getProductSku() { return productSku; }
    public void setProductSku(String productSku) { this.productSku = productSku; }

    public long getSupplierId() { return supplierId; }
    public void setSupplierId(long supplierId) { this.supplierId = supplierId; }

    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }

    public BigDecimal getMinUnitCost() { return minUnitCost; }
    public void setMinUnitCost(BigDecimal minUnitCost) { this.minUnitCost = minUnitCost; }

    public BigDecimal getMaxUnitCost() { return maxUnitCost; }
    public void setMaxUnitCost(BigDecimal maxUnitCost) { this.maxUnitCost = maxUnitCost; }

    public BigDecimal getAvgUnitCost() { return avgUnitCost; }
    public void setAvgUnitCost(BigDecimal avgUnitCost) { this.avgUnitCost = avgUnitCost; }

    public BigDecimal getLatestUnitCost() { return latestUnitCost; }
    public void setLatestUnitCost(BigDecimal latestUnitCost) { this.latestUnitCost = latestUnitCost; }

    public BigDecimal getPreviousUnitCost() { return previousUnitCost; }
    public void setPreviousUnitCost(BigDecimal previousUnitCost) { this.previousUnitCost = previousUnitCost; }

    public int getPurchaseCount() { return purchaseCount; }
    public void setPurchaseCount(int purchaseCount) { this.purchaseCount = purchaseCount; }

    public LocalDateTime getLastPurchaseDate() { return lastPurchaseDate; }
    public void setLastPurchaseDate(LocalDateTime lastPurchaseDate) { this.lastPurchaseDate = lastPurchaseDate; }

    public String getFormattedLastPurchaseDate() { return DateUtil.formatDateTime(lastPurchaseDate); }
}
