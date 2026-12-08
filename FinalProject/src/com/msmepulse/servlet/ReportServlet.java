package com.msmepulse.servlet;

import com.msmepulse.model.CategoryTotal;
import com.msmepulse.model.Expense;
import com.msmepulse.model.InventoryReportRow;
import com.msmepulse.model.ProductPerformance;
import com.msmepulse.model.ProfitReportSummary;
import com.msmepulse.model.Purchase;
import com.msmepulse.model.SalesPeriodSummary;
import com.msmepulse.service.ReportService;
import com.msmepulse.util.DateUtil;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ReportServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient ReportService reportService = new ReportService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            redirect(req, resp, "/reports/sales");
            return;
        }

        LocalDate[] range = DateUtil.resolveDateRange(req.getParameter("from"), req.getParameter("to"), 30);
        LocalDate from = range[0];
        LocalDate to = range[1];
        String groupBy = ValidationUtil.trimToEmpty(req.getParameter("groupBy"));
        if (groupBy.isEmpty()) groupBy = "DAILY";

        req.setAttribute("activeNav", "reports");
        req.setAttribute("fromDate", from.toString());
        req.setAttribute("toDate", to.toString());
        req.setAttribute("groupBy", groupBy.toUpperCase());

        switch (pathInfo) {
            case "/sales" -> {
                List<SalesPeriodSummary> periods = reportService.getSalesPeriodReport(businessId, from, to, groupBy);
                List<ProductPerformance> products = reportService.getProductPerformance(businessId, from, to);
                BigDecimal totalRev = periods.stream().map(SalesPeriodSummary::getRevenue).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal totalCogs = periods.stream().map(SalesPeriodSummary::getCogs).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal totalGross = periods.stream().map(SalesPeriodSummary::getGrossProfit).reduce(BigDecimal.ZERO, BigDecimal::add);
                int totalSales = periods.stream().mapToInt(SalesPeriodSummary::getSaleCount).sum();
                int totalUnits = periods.stream().mapToInt(SalesPeriodSummary::getUnitsSold).sum();

                req.setAttribute("activeReport", "sales");
                req.setAttribute("periods", periods);
                req.setAttribute("productPerformance", products);
                req.setAttribute("totalRevenue", totalRev);
                req.setAttribute("totalCogs", totalCogs);
                req.setAttribute("totalGrossProfit", totalGross);
                req.setAttribute("totalSalesCount", totalSales);
                req.setAttribute("totalUnitsSold", totalUnits);
                forward(req, resp, "reports/sales.jsp");
            }
            case "/inventory" -> {
                List<InventoryReportRow> rows = reportService.getInventoryReport(businessId, from, to);
                BigDecimal totalCostValue = rows.stream()
                        .filter(r -> r.getProduct().isActive())
                        .map(r -> r.getProduct().getStockValueCost())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal totalSellValue = rows.stream()
                        .filter(r -> r.getProduct().isActive())
                        .map(r -> r.getProduct().getStockValueSelling())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                long lowStockCount = rows.stream().filter(r -> r.getProduct().isLowStock()).count();
                long slowOrNoSalesCount = rows.stream()
                        .filter(r -> r.getProduct().isActive()
                                && ("NO_SALES".equals(r.getMovementStatus()) || "SLOW".equals(r.getMovementStatus())))
                        .count();

                req.setAttribute("activeReport", "inventory");
                req.setAttribute("inventoryRows", rows);
                req.setAttribute("totalCostValue", totalCostValue);
                req.setAttribute("totalSellValue", totalSellValue);
                req.setAttribute("lowStockCount", lowStockCount);
                req.setAttribute("slowCount", slowOrNoSalesCount);
                forward(req, resp, "reports/inventory.jsp");
            }
            case "/expenses" -> {
                List<CategoryTotal> catTotals = reportService.getExpenseCategorySummary(businessId, from, to);
                List<Expense> expenses = reportService.getExpenseRows(businessId, from, to);
                BigDecimal totalExpenses = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

                req.setAttribute("activeReport", "expenses");
                req.setAttribute("categoryTotals", catTotals);
                req.setAttribute("expenses", expenses);
                req.setAttribute("totalExpenses", totalExpenses);
                forward(req, resp, "reports/expenses.jsp");
            }
            case "/purchases" -> {
                String status = ValidationUtil.trimToEmpty(req.getParameter("status"));
                if (status.isEmpty()) status = "ALL";
                List<Purchase> purchases = reportService.getPurchaseRows(businessId, from, to, status);
                List<CategoryTotal> supplierTotals = reportService.getPurchaseTotalsBySupplier(purchases);
                BigDecimal receivedTotal = purchases.stream()
                        .filter(p -> "RECEIVED".equalsIgnoreCase(p.getStatus()))
                        .map(Purchase::getTotalAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal draftTotal = purchases.stream()
                        .filter(p -> "DRAFT".equalsIgnoreCase(p.getStatus()))
                        .map(Purchase::getTotalAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                req.setAttribute("activeReport", "purchases");
                req.setAttribute("purchases", purchases);
                req.setAttribute("supplierTotals", supplierTotals);
                req.setAttribute("receivedTotal", receivedTotal);
                req.setAttribute("draftTotal", draftTotal);
                req.setAttribute("status", status);
                forward(req, resp, "reports/purchases.jsp");
            }
            case "/profit" -> {
                ProfitReportSummary profit = reportService.getProfitReport(businessId, from, to);
                req.setAttribute("activeReport", "profit");
                req.setAttribute("profit", profit);
                forward(req, resp, "reports/profit.jsp");
            }
            case "/export" -> {
                String type = ValidationUtil.trimToEmpty(req.getParameter("type"));
                if (type.isEmpty()) type = "sales";
                String csv = reportService.exportCsv(businessId, type, from, to, groupBy);
                String safeType = type.replaceAll("[^a-zA-Z0-9_-]", "");
                String filename = "msmepulse-" + safeType + "-" + from + "_to_" + to + ".csv";
                resp.setContentType("text/csv;charset=UTF-8");
                resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
                resp.getWriter().write(csv);
            }
            default -> sendNotFound(req, resp, "Report not found.");
        }
    }
}
