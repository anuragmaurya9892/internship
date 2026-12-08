package com.msmepulse.model;

import java.math.BigDecimal;

public class MonthlySalesPoint {
    private String periodKey;
    private String label;
    private int saleCount;
    private BigDecimal revenue = BigDecimal.ZERO;
    private int barPercent;

    public MonthlySalesPoint() {
    }

    public MonthlySalesPoint(String periodKey, String label, int saleCount, BigDecimal revenue) {
        this.periodKey = periodKey;
        this.label = label;
        this.saleCount = saleCount;
        this.revenue = revenue != null ? revenue : BigDecimal.ZERO;
    }

    public String getPeriodKey() { return periodKey; }
    public void setPeriodKey(String periodKey) { this.periodKey = periodKey; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public int getSaleCount() { return saleCount; }
    public void setSaleCount(int saleCount) { this.saleCount = saleCount; }

    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }

    public int getBarPercent() { return barPercent; }
    public void setBarPercent(int barPercent) { this.barPercent = barPercent; }
}
