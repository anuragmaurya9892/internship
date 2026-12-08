package com.msmepulse.model;

import java.math.BigDecimal;

public class SalesPeriodSummary {
    private String periodLabel;
    private int saleCount;
    private int unitsSold;
    private BigDecimal revenue = BigDecimal.ZERO;
    private BigDecimal cogs = BigDecimal.ZERO;
    private BigDecimal grossProfit = BigDecimal.ZERO;

    public String getPeriodLabel() { return periodLabel; }
    public void setPeriodLabel(String periodLabel) { this.periodLabel = periodLabel; }

    public int getSaleCount() { return saleCount; }
    public void setSaleCount(int saleCount) { this.saleCount = saleCount; }

    public int getUnitsSold() { return unitsSold; }
    public void setUnitsSold(int unitsSold) { this.unitsSold = unitsSold; }

    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }

    public BigDecimal getCogs() { return cogs; }
    public void setCogs(BigDecimal cogs) { this.cogs = cogs; }

    public BigDecimal getGrossProfit() { return grossProfit; }
    public void setGrossProfit(BigDecimal grossProfit) { this.grossProfit = grossProfit; }
}
