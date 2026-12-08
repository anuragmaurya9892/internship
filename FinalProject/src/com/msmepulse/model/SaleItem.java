package com.msmepulse.model;

import java.math.BigDecimal;

public class SaleItem {
    private long id;
    private long businessId;
    private long saleId;
    private long productId;
    private String productName;
    private String productSku;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal unitCostSnapshot;
    private BigDecimal lineTotal;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getBusinessId() { return businessId; }
    public void setBusinessId(long businessId) { this.businessId = businessId; }

    public long getSaleId() { return saleId; }
    public void setSaleId(long saleId) { this.saleId = saleId; }

    public long getProductId() { return productId; }
    public void setProductId(long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getProductSku() { return productSku; }
    public void setProductSku(String productSku) { this.productSku = productSku; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getUnitCostSnapshot() { return unitCostSnapshot; }
    public void setUnitCostSnapshot(BigDecimal unitCostSnapshot) { this.unitCostSnapshot = unitCostSnapshot; }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }

    public BigDecimal getLineCost() {
        if (unitCostSnapshot == null) return BigDecimal.ZERO;
        return unitCostSnapshot.multiply(BigDecimal.valueOf(quantity));
    }

    public BigDecimal getLineGrossProfit() {
        if (lineTotal == null) return BigDecimal.ZERO;
        return lineTotal.subtract(getLineCost());
    }
}
