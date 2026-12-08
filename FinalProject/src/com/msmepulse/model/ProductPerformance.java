package com.msmepulse.model;

import java.math.BigDecimal;

public class ProductPerformance {
    private long productId;
    private String productName;
    private String sku;
    private String categoryName;
    private int unitsSold;
    private BigDecimal revenue = BigDecimal.ZERO;
    private BigDecimal cogs = BigDecimal.ZERO;
    private BigDecimal grossProfit = BigDecimal.ZERO;
    private int currentStock;
    private int minimumStock;
    private BigDecimal avgDailySales;
    private Integer stockCoverageDays;

    public long getProductId() { return productId; }
    public void setProductId(long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public int getUnitsSold() { return unitsSold; }
    public void setUnitsSold(int unitsSold) { this.unitsSold = unitsSold; }

    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }

    public BigDecimal getCogs() { return cogs; }
    public void setCogs(BigDecimal cogs) { this.cogs = cogs; }

    public BigDecimal getGrossProfit() { return grossProfit; }
    public void setGrossProfit(BigDecimal grossProfit) { this.grossProfit = grossProfit; }

    public int getCurrentStock() { return currentStock; }
    public void setCurrentStock(int currentStock) { this.currentStock = currentStock; }

    public int getMinimumStock() { return minimumStock; }
    public void setMinimumStock(int minimumStock) { this.minimumStock = minimumStock; }

    public BigDecimal getAvgDailySales() { return avgDailySales; }
    public void setAvgDailySales(BigDecimal avgDailySales) { this.avgDailySales = avgDailySales; }

    public Integer getStockCoverageDays() { return stockCoverageDays; }
    public void setStockCoverageDays(Integer stockCoverageDays) { this.stockCoverageDays = stockCoverageDays; }
}
