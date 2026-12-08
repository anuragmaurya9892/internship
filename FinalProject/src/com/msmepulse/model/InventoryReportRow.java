package com.msmepulse.model;

import java.math.BigDecimal;

public class InventoryReportRow {
    private Product product;
    private int unitsSoldLookback;
    private BigDecimal avgDailySales;
    private Integer coverageDays;
    private String movementStatus; // FAST, NORMAL, SLOW, NO_SALES

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public int getUnitsSoldLookback() { return unitsSoldLookback; }
    public void setUnitsSoldLookback(int unitsSoldLookback) { this.unitsSoldLookback = unitsSoldLookback; }

    public BigDecimal getAvgDailySales() { return avgDailySales; }
    public void setAvgDailySales(BigDecimal avgDailySales) { this.avgDailySales = avgDailySales; }

    public Integer getCoverageDays() { return coverageDays; }
    public void setCoverageDays(Integer coverageDays) { this.coverageDays = coverageDays; }

    public String getMovementStatus() { return movementStatus; }
    public void setMovementStatus(String movementStatus) { this.movementStatus = movementStatus; }
}
