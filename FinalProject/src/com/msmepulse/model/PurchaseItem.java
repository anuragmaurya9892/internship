package com.msmepulse.model;

import java.math.BigDecimal;

public class PurchaseItem {
    private long id;
    private long businessId;
    private long purchaseId;
    private long productId;
    private String productName;
    private String productSku;
    private int quantity;
    private BigDecimal unitCost;
    private BigDecimal lineTotal;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getBusinessId() { return businessId; }
    public void setBusinessId(long businessId) { this.businessId = businessId; }

    public long getPurchaseId() { return purchaseId; }
    public void setPurchaseId(long purchaseId) { this.purchaseId = purchaseId; }

    public long getProductId() { return productId; }
    public void setProductId(long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getProductSku() { return productSku; }
    public void setProductSku(String productSku) { this.productSku = productSku; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
}
