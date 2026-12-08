package com.msmepulse.service;

import com.msmepulse.dao.DashboardDAO;
import com.msmepulse.dao.ExpenseDAO;
import com.msmepulse.dao.ProductDAO;
import com.msmepulse.dao.SupplierDAO;
import com.msmepulse.model.CategoryTotal;
import com.msmepulse.model.Insight;
import com.msmepulse.model.Product;
import com.msmepulse.model.ProductPerformance;
import com.msmepulse.model.SupplierPriceComparison;
import com.msmepulse.util.DateUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Deterministic rule-based operational insight engine (FR-34).
 * Uses Java Collections, Lambdas, Comparators, and Stream API to analyze inventory,
 * sales momentum, supplier pricing, and expense trends.
 */
public class InsightService {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ProductDAO productDAO = new ProductDAO();
    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final ExpenseDAO expenseDAO = new ExpenseDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();

    public List<Insight> generateInsights(long businessId, int lookbackDays) {
        int days = Math.max(7, Math.min(lookbackDays, 180));
        LocalDate today = DateUtil.today();
        LocalDate currentFrom = today.minusDays(days - 1L);
        LocalDate prevTo = currentFrom.minusDays(1L);
        LocalDate prevFrom = prevTo.minusDays(days - 1L);

        List<Insight> insights = new ArrayList<>();

        List<Product> activeProducts = productDAO.listActiveByBusiness(businessId);
        List<ProductPerformance> salesPerf = dashboardDAO.productSalesInRange(businessId, currentFrom, today);
        Map<Long, ProductPerformance> perfByProductId = salesPerf.stream()
                .collect(Collectors.toMap(ProductPerformance::getProductId, p -> p, (a, b) -> a));

        // Rule 1: Out-of-stock and Low-stock alerts with coverage days estimate
        evaluateStockRisks(activeProducts, perfByProductId, days, insights);

        // Rule 2: Slow-moving / No recent sales products
        evaluateSlowMovingProducts(activeProducts, perfByProductId, days, insights);

        // Rule 3: Declining sales trend (current window vs prior equal window)
        evaluateSalesTrend(businessId, currentFrom, today, prevFrom, prevTo, days, insights);

        // Rule 4: Supplier price changes and multi-supplier savings opportunities
        evaluateSupplierPrices(businessId, insights);

        // Rule 5: Rising operating expenses
        evaluateExpenseTrend(businessId, currentFrom, today, prevFrom, prevTo, days, insights);

        // Rule 6: Best-selling products summary (positive informational signal)
        evaluateBestSellers(salesPerf, days, insights);

        return insights.stream()
                .sorted(Comparator.comparingInt(Insight::getSeverityRank)
                        .thenComparing(Insight::getCategory)
                        .thenComparing(Insight::getTitle))
                .toList();
    }

    private void evaluateStockRisks(List<Product> activeProducts,
                                    Map<Long, ProductPerformance> perfByProductId,
                                    int lookbackDays,
                                    List<Insight> insights) {
        List<Product> outOfStock = activeProducts.stream()
                .filter(p -> p.getStockQuantity() == 0)
                .sorted(Comparator.comparing(Product::getName))
                .toList();

        for (Product p : outOfStock) {
            ProductPerformance perf = perfByProductId.get(p.getId());
            int sold = perf != null ? perf.getUnitsSold() : 0;
            String extra = sold > 0
                    ? " Sold " + sold + " units in the last " + lookbackDays + " days."
                    : " Reorder threshold is " + p.getMinimumStock() + " units.";
            insights.add(new Insight(
                    Insight.CRITICAL,
                    "Inventory",
                    "Out of Stock: " + p.getName() + " (" + p.getSku() + ")",
                    "Available stock is 0 units." + extra,
                    "Create and receive a purchase order immediately to avoid missed sales.",
                    "/purchases/new",
                    "Create Purchase"
            ));
        }

        List<Product> lowStock = activeProducts.stream()
                .filter(p -> p.getStockQuantity() > 0 && p.getStockQuantity() <= p.getMinimumStock())
                .sorted(Comparator.comparingInt(Product::getStockQuantity))
                .toList();

        for (Product p : lowStock) {
            ProductPerformance perf = perfByProductId.get(p.getId());
            int sold = perf != null ? perf.getUnitsSold() : 0;
            String coverageText = "";
            if (sold >= 3) {
                BigDecimal avgDaily = BigDecimal.valueOf(sold)
                        .divide(BigDecimal.valueOf(lookbackDays), 2, RoundingMode.HALF_UP);
                if (avgDaily.compareTo(BigDecimal.ZERO) > 0) {
                    int coverageDays = BigDecimal.valueOf(p.getStockQuantity())
                            .divide(avgDaily, 0, RoundingMode.FLOOR)
                            .intValue();
                    coverageText = " Estimated stock coverage: ~" + coverageDays + " day(s) at "
                            + avgDaily + " units/day.";
                }
            }
            insights.add(new Insight(
                    Insight.WARNING,
                    "Inventory",
                    "Low Stock: " + p.getName() + " (" + p.getSku() + ")",
                    "Current stock (" + p.getStockQuantity() + ") is at or below minimum threshold ("
                            + p.getMinimumStock() + ")." + coverageText,
                    "Plan a replenishment purchase order before inventory reaches zero.",
                    "/purchases/new",
                    "Restock Now"
            ));
        }
    }

    private void evaluateSlowMovingProducts(List<Product> activeProducts,
                                            Map<Long, ProductPerformance> perfByProductId,
                                            int lookbackDays,
                                            List<Insight> insights) {
        List<Product> noSalesProducts = activeProducts.stream()
                .filter(p -> p.getStockQuantity() > 0)
                .filter(p -> {
                    ProductPerformance perf = perfByProductId.get(p.getId());
                    return perf == null || perf.getUnitsSold() == 0;
                })
                .sorted(Comparator.comparing(Product::getStockValueCost).reversed())
                .toList();

        if (!noSalesProducts.isEmpty()) {
            BigDecimal tiedUpValue = noSalesProducts.stream()
                    .map(Product::getStockValueCost)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            String topNames = noSalesProducts.stream()
                    .limit(3)
                    .map(p -> p.getName() + " (" + p.getStockQuantity() + " units)")
                    .collect(Collectors.joining(", "));
            insights.add(new Insight(
                    Insight.WARNING,
                    "Slow-Moving Stock",
                    noSalesProducts.size() + " Active Product(s) Had No Sales in Last " + lookbackDays + " Days",
                    "Products with zero recorded sales in the last " + lookbackDays + " days include: "
                            + topNames + ". Estimated inventory cost tied up: \u20B9" + tiedUpValue + ".",
                    "Review pricing, bundle with fast-moving items, or pause reordering until current stock clears.",
                    "/reports/inventory",
                    "View Inventory Report"
            ));
        }
    }

    private void evaluateSalesTrend(long businessId, LocalDate currentFrom, LocalDate currentTo,
                                    LocalDate prevFrom, LocalDate prevTo, int lookbackDays,
                                    List<Insight> insights) {
        BigDecimal currentRev = dashboardDAO.sumRevenueInRange(businessId, currentFrom, currentTo);
        BigDecimal prevRev = dashboardDAO.sumRevenueInRange(businessId, prevFrom, prevTo);

        if (prevRev.compareTo(BigDecimal.ZERO) > 0 && currentRev.compareTo(prevRev) < 0) {
            BigDecimal dropPct = prevRev.subtract(currentRev)
                    .multiply(HUNDRED)
                    .divide(prevRev, 1, RoundingMode.HALF_UP);
            if (dropPct.compareTo(BigDecimal.valueOf(15)) >= 0) {
                insights.add(new Insight(
                        dropPct.compareTo(BigDecimal.valueOf(30)) >= 0 ? Insight.CRITICAL : Insight.WARNING,
                        "Sales Trend",
                        "Sales Revenue Declined by " + dropPct + "% Over Last " + lookbackDays + " Days",
                        "Revenue was \u20B9" + currentRev.setScale(2, RoundingMode.HALF_UP)
                                + " compared to \u20B9" + prevRev.setScale(2, RoundingMode.HALF_UP)
                                + " in the preceding " + lookbackDays + "-day window.",
                        "Inspect top-selling product stockouts and compare daily sales performance in the Sales Report.",
                        "/reports/sales",
                        "Inspect Sales Report"
                ));
            }
        }
    }

    private void evaluateSupplierPrices(long businessId, List<Insight> insights) {
        // 1. Price increase from the same supplier over consecutive purchases
        List<DashboardDAO.PurchaseCostRecord> history = dashboardDAO.purchaseCostHistory(businessId);
        Map<String, List<DashboardDAO.PurchaseCostRecord>> grouped = history.stream()
                .collect(Collectors.groupingBy(r -> r.productId() + ":" + r.supplierId()));

        for (List<DashboardDAO.PurchaseCostRecord> records : grouped.values()) {
            if (records.size() >= 2) {
                DashboardDAO.PurchaseCostRecord prev = records.get(records.size() - 2);
                DashboardDAO.PurchaseCostRecord latest = records.get(records.size() - 1);
                if (prev.unitCost().compareTo(BigDecimal.ZERO) > 0
                        && latest.unitCost().compareTo(prev.unitCost()) > 0) {
                    BigDecimal increasePct = latest.unitCost().subtract(prev.unitCost())
                            .multiply(HUNDRED)
                            .divide(prev.unitCost(), 1, RoundingMode.HALF_UP);
                    if (increasePct.compareTo(BigDecimal.valueOf(5)) >= 0) {
                        insights.add(new Insight(
                                Insight.WARNING,
                                "Supplier Pricing",
                                "Supplier Cost Increased " + increasePct + "% for " + latest.productName(),
                                latest.supplierName() + " unit cost rose from \u20B9"
                                        + prev.unitCost().setScale(2, RoundingMode.HALF_UP)
                                        + " to \u20B9" + latest.unitCost().setScale(2, RoundingMode.HALF_UP) + ".",
                                "Compare alternate supplier quotes or review selling price to protect gross margin.",
                                "/suppliers/prices",
                                "Compare Supplier Prices"
                        ));
                    }
                }
            }
        }

        // 2. Price gap across multiple suppliers for the same product
        List<SupplierPriceComparison> comparisons = supplierDAO.findPriceComparisons(businessId, null);
        Map<Long, List<SupplierPriceComparison>> byProduct = comparisons.stream()
                .collect(Collectors.groupingBy(SupplierPriceComparison::getProductId));

        for (List<SupplierPriceComparison> suppliers : byProduct.values()) {
            if (suppliers.size() >= 2) {
                SupplierPriceComparison cheapest = suppliers.stream()
                        .filter(s -> s.getLatestUnitCost() != null)
                        .min(Comparator.comparing(SupplierPriceComparison::getLatestUnitCost))
                        .orElse(null);
                SupplierPriceComparison priciest = suppliers.stream()
                        .filter(s -> s.getLatestUnitCost() != null)
                        .max(Comparator.comparing(SupplierPriceComparison::getLatestUnitCost))
                        .orElse(null);
                if (cheapest != null && priciest != null
                        && cheapest.getLatestUnitCost().compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal diff = priciest.getLatestUnitCost().subtract(cheapest.getLatestUnitCost());
                    BigDecimal diffPct = diff.multiply(HUNDRED)
                            .divide(cheapest.getLatestUnitCost(), 1, RoundingMode.HALF_UP);
                    if (diffPct.compareTo(BigDecimal.valueOf(8)) >= 0) {
                        insights.add(new Insight(
                                Insight.INFO,
                                "Supplier Savings",
                                "Supplier Price Variance (" + diffPct + "%) on " + cheapest.getProductName(),
                                cheapest.getSupplierName() + " recently supplied at \u20B9"
                                        + cheapest.getLatestUnitCost().setScale(2, RoundingMode.HALF_UP)
                                        + " vs \u20B9" + priciest.getLatestUnitCost().setScale(2, RoundingMode.HALF_UP)
                                        + " from " + priciest.getSupplierName() + ".",
                                "Prefer " + cheapest.getSupplierName() + " for upcoming reorders or renegotiate rates.",
                                "/suppliers/prices?productId=" + cheapest.getProductId(),
                                "Compare Prices"
                        ));
                    }
                }
            }
        }
    }

    private void evaluateExpenseTrend(long businessId, LocalDate currentFrom, LocalDate currentTo,
                                      LocalDate prevFrom, LocalDate prevTo, int lookbackDays,
                                      List<Insight> insights) {
        BigDecimal currentExp = expenseDAO.sumByDateRange(businessId, currentFrom, currentTo);
        BigDecimal prevExp = expenseDAO.sumByDateRange(businessId, prevFrom, prevTo);

        if (prevExp.compareTo(BigDecimal.ZERO) > 0 && currentExp.compareTo(prevExp) > 0) {
            BigDecimal risePct = currentExp.subtract(prevExp)
                    .multiply(HUNDRED)
                    .divide(prevExp, 1, RoundingMode.HALF_UP);
            if (risePct.compareTo(BigDecimal.valueOf(20)) >= 0) {
                List<CategoryTotal> topCategories = expenseDAO.totalsByCategory(businessId, currentFrom, currentTo);
                String topCatText = topCategories.isEmpty() ? ""
                        : " Top category: " + topCategories.get(0).getCategory()
                        + " (\u20B9" + topCategories.get(0).getTotal().setScale(2, RoundingMode.HALF_UP) + ").";
                insights.add(new Insight(
                        Insight.WARNING,
                        "Expenses",
                        "Operating Expenses Rose " + risePct + "% in Last " + lookbackDays + " Days",
                        "Recorded expenses reached \u20B9" + currentExp.setScale(2, RoundingMode.HALF_UP)
                                + " vs \u20B9" + prevExp.setScale(2, RoundingMode.HALF_UP)
                                + " in the prior period." + topCatText,
                        "Audit recurring overhead in the Expense Report to keep estimated operating margin healthy.",
                        "/reports/expenses",
                        "Review Expenses"
                ));
            }
        }
    }

    private void evaluateBestSellers(List<ProductPerformance> salesPerf, int lookbackDays, List<Insight> insights) {
        List<ProductPerformance> top = salesPerf.stream()
                .filter(p -> p.getUnitsSold() > 0)
                .sorted(Comparator.comparingInt(ProductPerformance::getUnitsSold).reversed()
                        .thenComparing(ProductPerformance::getRevenue, Comparator.reverseOrder()))
                .limit(3)
                .toList();

        if (!top.isEmpty()) {
            String summary = top.stream()
                    .map(p -> p.getProductName() + " (" + p.getUnitsSold() + " units, \u20B9"
                            + p.getRevenue().setScale(2, RoundingMode.HALF_UP) + ")")
                    .collect(Collectors.joining("; "));
            insights.add(new Insight(
                    Insight.INFO,
                    "Top Performers",
                    "Top Selling Products (Last " + lookbackDays + " Days)",
                    "Best sellers by unit volume: " + summary + ".",
                    "Maintain healthy safety stock thresholds on these high-velocity SKUs.",
                    "/reports/sales",
                    "View Sales Report"
            ));
        }
    }
}
