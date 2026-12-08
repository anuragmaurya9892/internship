package com.msmepulse.service;

import com.msmepulse.dao.DashboardDAO;
import com.msmepulse.dao.ExpenseDAO;
import com.msmepulse.dao.ProductDAO;
import com.msmepulse.dao.PurchaseDAO;
import com.msmepulse.dao.SaleDAO;
import com.msmepulse.model.CategoryTotal;
import com.msmepulse.model.DashboardSummary;
import com.msmepulse.model.Expense;
import com.msmepulse.model.InventoryReportRow;
import com.msmepulse.model.Product;
import com.msmepulse.model.ProductPerformance;
import com.msmepulse.model.ProfitReportSummary;
import com.msmepulse.model.Purchase;
import com.msmepulse.model.Sale;
import com.msmepulse.model.SalesPeriodSummary;
import com.msmepulse.util.CsvUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ReportService {
    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final SaleDAO saleDAO = new SaleDAO();
    private final PurchaseDAO purchaseDAO = new PurchaseDAO();
    private final ExpenseDAO expenseDAO = new ExpenseDAO();
    private final ExpenseService expenseService = new ExpenseService();

    public List<SalesPeriodSummary> getSalesPeriodReport(long businessId, LocalDate from, LocalDate to, String groupBy) {
        return dashboardDAO.salesByPeriod(businessId, from, to, groupBy);
    }

    public List<ProductPerformance> getProductPerformance(long businessId, LocalDate from, LocalDate to) {
        long days = Math.max(1L, ChronoUnit.DAYS.between(from, to) + 1L);
        return dashboardDAO.productSalesInRange(businessId, from, to).stream()
                .peek(pp -> {
                    if (pp.getUnitsSold() > 0) {
                        BigDecimal avgDaily = BigDecimal.valueOf(pp.getUnitsSold())
                                .divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
                        pp.setAvgDailySales(avgDaily);
                        if (avgDaily.compareTo(BigDecimal.ZERO) > 0 && pp.getUnitsSold() >= 3) {
                            int cov = BigDecimal.valueOf(pp.getCurrentStock())
                                    .divide(avgDaily, 0, RoundingMode.FLOOR)
                                    .intValue();
                            pp.setStockCoverageDays(cov);
                        }
                    }
                })
                .sorted(Comparator.comparingInt(ProductPerformance::getUnitsSold).reversed()
                        .thenComparing(ProductPerformance::getRevenue, Comparator.reverseOrder()))
                .toList();
    }

    public List<InventoryReportRow> getInventoryReport(long businessId, LocalDate from, LocalDate to) {
        long days = Math.max(1L, ChronoUnit.DAYS.between(from, to) + 1L);
        List<Product> products = productDAO.listAllByBusiness(businessId);
        Map<Long, ProductPerformance> perfMap = dashboardDAO.productSalesInRange(businessId, from, to).stream()
                .collect(Collectors.toMap(ProductPerformance::getProductId, p -> p, (a, b) -> a));

        return products.stream().map(p -> {
            InventoryReportRow row = new InventoryReportRow();
            row.setProduct(p);
            ProductPerformance perf = perfMap.get(p.getId());
            int sold = perf != null ? perf.getUnitsSold() : 0;
            row.setUnitsSoldLookback(sold);
            if (sold > 0) {
                BigDecimal avgDaily = BigDecimal.valueOf(sold)
                        .divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
                row.setAvgDailySales(avgDaily);
                if (sold >= 3 && avgDaily.compareTo(BigDecimal.ZERO) > 0) {
                    row.setCoverageDays(BigDecimal.valueOf(p.getStockQuantity())
                            .divide(avgDaily, 0, RoundingMode.FLOOR)
                            .intValue());
                }
            }
            if (sold == 0) {
                row.setMovementStatus("NO_SALES");
            } else if (sold <= 2) {
                row.setMovementStatus("SLOW");
            } else if (sold >= 15) {
                row.setMovementStatus("FAST");
            } else {
                row.setMovementStatus("NORMAL");
            }
            return row;
        }).toList();
    }

    public List<CategoryTotal> getExpenseCategorySummary(long businessId, LocalDate from, LocalDate to) {
        return expenseService.totalsByCategory(businessId, from, to);
    }

    public List<Expense> getExpenseRows(long businessId, LocalDate from, LocalDate to) {
        return expenseDAO.list(businessId, from, to, null, null);
    }

    public List<Purchase> getPurchaseRows(long businessId, LocalDate from, LocalDate to, String status) {
        return purchaseDAO.list(businessId, from, to, status, null, null, 0);
    }

    public List<CategoryTotal> getPurchaseTotalsBySupplier(List<Purchase> purchases) {
        Map<String, List<Purchase>> bySupplier = purchases.stream()
                .filter(p -> !"CANCELLED".equalsIgnoreCase(p.getStatus()))
                .collect(Collectors.groupingBy(Purchase::getSupplierName));

        List<CategoryTotal> totals = bySupplier.entrySet().stream()
                .map(e -> new CategoryTotal(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().map(Purchase::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add)
                ))
                .sorted(Comparator.comparing(CategoryTotal::getTotal).reversed())
                .toList();

        BigDecimal max = totals.stream().map(CategoryTotal::getTotal).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        if (max.compareTo(BigDecimal.ZERO) > 0) {
            totals.forEach(ct -> ct.setBarPercent(
                    ct.getTotal().multiply(BigDecimal.valueOf(100)).divide(max, 0, RoundingMode.HALF_UP).intValue()
            ));
        }
        return totals;
    }

    public ProfitReportSummary getProfitReport(long businessId, LocalDate from, LocalDate to) {
        DashboardSummary fin = new DashboardSummary();
        dashboardDAO.loadFinancialSummary(businessId, from, to, fin);

        ProfitReportSummary profit = new ProfitReportSummary();
        profit.setCompletedSalesCount(fin.getSalesCount());
        profit.setSalesRevenue(fin.getSalesRevenue());
        profit.setCostOfGoodsSold(fin.getCostOfGoodsSold());
        profit.setGrossProfit(fin.getGrossProfit());
        profit.setOperatingExpenses(fin.getOperatingExpenses());
        profit.setEstimatedOperatingProfit(fin.getEstimatedOperatingProfit());
        profit.setExpensesByCategory(expenseService.totalsByCategory(businessId, from, to));
        profit.setProductProfits(getProductPerformance(businessId, from, to).stream()
                .filter(p -> p.getUnitsSold() > 0)
                .toList());
        return profit;
    }

    public String exportCsv(long businessId, String type, LocalDate from, LocalDate to, String groupBy) {
        StringBuilder csv = new StringBuilder();
        String reportType = type == null ? "sales" : type.toLowerCase();

        switch (reportType) {
            case "inventory" -> {
                csv.append(CsvUtil.row("SKU", "Product Name", "Category", "Status", "Purchase Price (INR)",
                        "Selling Price (INR)", "Stock Qty", "Min Stock", "Low Stock", "Stock Value Cost (INR)",
                        "Units Sold (Period)", "Est. Coverage Days", "Movement"));
                for (InventoryReportRow row : getInventoryReport(businessId, from, to)) {
                    Product p = row.getProduct();
                    csv.append(CsvUtil.row(
                            p.getSku(), p.getName(), p.getCategoryName(), p.isActive() ? "ACTIVE" : "INACTIVE",
                            p.getPurchasePrice(), p.getSellingPrice(), p.getStockQuantity(), p.getMinimumStock(),
                            p.isLowStock() ? "YES" : "NO", p.getStockValueCost(),
                            row.getUnitsSoldLookback(),
                            row.getCoverageDays() != null ? row.getCoverageDays() : "Insufficient history",
                            row.getMovementStatus()
                    ));
                }
            }
            case "expenses" -> {
                csv.append(CsvUtil.row("Date", "Category", "Amount (INR)", "Description", "Recorded By"));
                for (Expense e : getExpenseRows(businessId, from, to)) {
                    csv.append(CsvUtil.row(
                            e.getExpenseDate(), e.getCategory(), e.getAmount(), e.getDescription(), e.getCreatedByName()
                    ));
                }
            }
            case "purchases" -> {
                csv.append(CsvUtil.row("Purchase Number", "Date", "Supplier", "Status", "Items", "Total Amount (INR)", "Received At"));
                for (Purchase p : getPurchaseRows(businessId, from, to, "ALL")) {
                    csv.append(CsvUtil.row(
                            p.getPurchaseNumber(), p.getFormattedPurchaseDate(), p.getSupplierName(),
                            p.getStatus(), p.getItemCount(), p.getTotalAmount(), p.getFormattedReceivedAt()
                    ));
                }
            }
            case "profit" -> {
                ProfitReportSummary pr = getProfitReport(businessId, from, to);
                csv.append(CsvUtil.row("Metric", "Amount (INR)", "Period From", "Period To"));
                csv.append(CsvUtil.row("Sales Revenue", pr.getSalesRevenue(), from, to));
                csv.append(CsvUtil.row("Cost of Goods Sold (COGS)", pr.getCostOfGoodsSold(), from, to));
                csv.append(CsvUtil.row("Estimated Gross Profit", pr.getGrossProfit(), from, to));
                csv.append(CsvUtil.row("Recorded Operating Expenses", pr.getOperatingExpenses(), from, to));
                csv.append(CsvUtil.row("Estimated Operating Profit", pr.getEstimatedOperatingProfit(), from, to));
                csv.append(CsvUtil.row("", "", "", ""));
                csv.append(CsvUtil.row("Product SKU", "Product Name", "Units Sold", "Revenue (INR)", "COGS (INR)", "Gross Profit (INR)"));
                for (ProductPerformance pp : pr.getProductProfits()) {
                    csv.append(CsvUtil.row(pp.getSku(), pp.getProductName(), pp.getUnitsSold(),
                            pp.getRevenue(), pp.getCogs(), pp.getGrossProfit()));
                }
            }
            default -> {
                csv.append(CsvUtil.row("Period", "Sales Count", "Units Sold", "Revenue (INR)", "COGS (INR)", "Gross Profit (INR)"));
                for (SalesPeriodSummary row : getSalesPeriodReport(businessId, from, to, groupBy)) {
                    csv.append(CsvUtil.row(
                            row.getPeriodLabel(), row.getSaleCount(), row.getUnitsSold(),
                            row.getRevenue(), row.getCogs(), row.getGrossProfit()
                    ));
                }
                csv.append(CsvUtil.row("", "", "", "", "", ""));
                csv.append(CsvUtil.row("Sale Number", "Sale Date", "Status", "Line Items", "Total Amount (INR)", "Created By"));
                for (Sale s : saleDAO.list(businessId, from, to, null, 0)) {
                    csv.append(CsvUtil.row(
                            s.getSaleNumber(), s.getFormattedSaleDate(), s.getStatus(),
                            s.getItemCount(), s.getTotalAmount(), s.getCreatedByName()
                    ));
                }
            }
        }
        return csv.toString();
    }
}
