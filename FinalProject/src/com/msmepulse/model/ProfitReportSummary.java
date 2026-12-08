package com.msmepulse.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class ProfitReportSummary {
    private BigDecimal salesRevenue = BigDecimal.ZERO;
    private BigDecimal costOfGoodsSold = BigDecimal.ZERO;
    private BigDecimal grossProfit = BigDecimal.ZERO;
    private BigDecimal operatingExpenses = BigDecimal.ZERO;
    private BigDecimal estimatedOperatingProfit = BigDecimal.ZERO;
    private int completedSalesCount;
    private List<CategoryTotal> expensesByCategory = new ArrayList<>();
    private List<ProductPerformance> productProfits = new ArrayList<>();

    public BigDecimal getSalesRevenue() { return salesRevenue; }
    public void setSalesRevenue(BigDecimal salesRevenue) { this.salesRevenue = salesRevenue; }

    public BigDecimal getCostOfGoodsSold() { return costOfGoodsSold; }
    public void setCostOfGoodsSold(BigDecimal costOfGoodsSold) { this.costOfGoodsSold = costOfGoodsSold; }

    public BigDecimal getGrossProfit() { return grossProfit; }
    public void setGrossProfit(BigDecimal grossProfit) { this.grossProfit = grossProfit; }

    public BigDecimal getOperatingExpenses() { return operatingExpenses; }
    public void setOperatingExpenses(BigDecimal operatingExpenses) { this.operatingExpenses = operatingExpenses; }

    public BigDecimal getEstimatedOperatingProfit() { return estimatedOperatingProfit; }
    public void setEstimatedOperatingProfit(BigDecimal estimatedOperatingProfit) { this.estimatedOperatingProfit = estimatedOperatingProfit; }

    public int getCompletedSalesCount() { return completedSalesCount; }
    public void setCompletedSalesCount(int completedSalesCount) { this.completedSalesCount = completedSalesCount; }

    public List<CategoryTotal> getExpensesByCategory() { return expensesByCategory; }
    public void setExpensesByCategory(List<CategoryTotal> expensesByCategory) { this.expensesByCategory = expensesByCategory; }

    public List<ProductPerformance> getProductProfits() { return productProfits; }
    public void setProductProfits(List<ProductPerformance> productProfits) { this.productProfits = productProfits; }

    public BigDecimal getGrossMarginPercent() {
        if (salesRevenue == null || salesRevenue.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return grossProfit.multiply(BigDecimal.valueOf(100))
                .divide(salesRevenue, 1, RoundingMode.HALF_UP);
    }

    public BigDecimal getOperatingMarginPercent() {
        if (salesRevenue == null || salesRevenue.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return estimatedOperatingProfit.multiply(BigDecimal.valueOf(100))
                .divide(salesRevenue, 1, RoundingMode.HALF_UP);
    }
}
