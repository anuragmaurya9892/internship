package com.msmepulse.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardSummary {
    private BigDecimal salesRevenue = BigDecimal.ZERO;
    private BigDecimal costOfGoodsSold = BigDecimal.ZERO;
    private BigDecimal grossProfit = BigDecimal.ZERO;
    private BigDecimal operatingExpenses = BigDecimal.ZERO;
    private BigDecimal estimatedOperatingProfit = BigDecimal.ZERO;
    private BigDecimal receivedPurchasesTotal = BigDecimal.ZERO;
    private int salesCount;
    private int activeProductCount;
    private int totalProductCount;
    private int lowStockCount;
    private int outOfStockCount;
    private int draftPurchaseCount;
    private List<MonthlySalesPoint> monthlySales = new ArrayList<>();
    private List<ProductPerformance> bestSellers = new ArrayList<>();
    private List<Sale> recentSales = new ArrayList<>();
    private List<Purchase> recentPurchases = new ArrayList<>();
    private List<Product> lowStockProducts = new ArrayList<>();
    private List<Insight> insights = new ArrayList<>();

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

    public BigDecimal getReceivedPurchasesTotal() { return receivedPurchasesTotal; }
    public void setReceivedPurchasesTotal(BigDecimal receivedPurchasesTotal) { this.receivedPurchasesTotal = receivedPurchasesTotal; }

    public int getSalesCount() { return salesCount; }
    public void setSalesCount(int salesCount) { this.salesCount = salesCount; }

    public int getActiveProductCount() { return activeProductCount; }
    public void setActiveProductCount(int activeProductCount) { this.activeProductCount = activeProductCount; }

    public int getTotalProductCount() { return totalProductCount; }
    public void setTotalProductCount(int totalProductCount) { this.totalProductCount = totalProductCount; }

    public int getLowStockCount() { return lowStockCount; }
    public void setLowStockCount(int lowStockCount) { this.lowStockCount = lowStockCount; }

    public int getOutOfStockCount() { return outOfStockCount; }
    public void setOutOfStockCount(int outOfStockCount) { this.outOfStockCount = outOfStockCount; }

    public int getDraftPurchaseCount() { return draftPurchaseCount; }
    public void setDraftPurchaseCount(int draftPurchaseCount) { this.draftPurchaseCount = draftPurchaseCount; }

    public List<MonthlySalesPoint> getMonthlySales() { return monthlySales; }
    public void setMonthlySales(List<MonthlySalesPoint> monthlySales) { this.monthlySales = monthlySales; }

    public List<ProductPerformance> getBestSellers() { return bestSellers; }
    public void setBestSellers(List<ProductPerformance> bestSellers) { this.bestSellers = bestSellers; }

    public List<Sale> getRecentSales() { return recentSales; }
    public void setRecentSales(List<Sale> recentSales) { this.recentSales = recentSales; }

    public List<Purchase> getRecentPurchases() { return recentPurchases; }
    public void setRecentPurchases(List<Purchase> recentPurchases) { this.recentPurchases = recentPurchases; }

    public List<Product> getLowStockProducts() { return lowStockProducts; }
    public void setLowStockProducts(List<Product> lowStockProducts) { this.lowStockProducts = lowStockProducts; }

    public List<Insight> getInsights() { return insights; }
    public void setInsights(List<Insight> insights) { this.insights = insights; }
}
