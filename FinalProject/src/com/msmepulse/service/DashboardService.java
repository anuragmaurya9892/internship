package com.msmepulse.service;

import com.msmepulse.dao.DashboardDAO;
import com.msmepulse.dao.ProductDAO;
import com.msmepulse.dao.PurchaseDAO;
import com.msmepulse.dao.SaleDAO;
import com.msmepulse.model.DashboardSummary;
import com.msmepulse.model.MonthlySalesPoint;
import com.msmepulse.model.ProductPerformance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class DashboardService {
    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final SaleDAO saleDAO = new SaleDAO();
    private final PurchaseDAO purchaseDAO = new PurchaseDAO();
    private final InsightService insightService = new InsightService();

    public DashboardSummary buildDashboard(long businessId, LocalDate from, LocalDate to) {
        DashboardSummary summary = new DashboardSummary();

        dashboardDAO.loadFinancialSummary(businessId, from, to, summary);
        dashboardDAO.loadProductCounts(businessId, summary);

        List<MonthlySalesPoint> monthly = dashboardDAO.monthlySales(businessId, 6, to);
        BigDecimal maxRev = monthly.stream()
                .map(MonthlySalesPoint::getRevenue)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        if (maxRev.compareTo(BigDecimal.ZERO) > 0) {
            monthly.forEach(pt -> pt.setBarPercent(
                    pt.getRevenue().multiply(BigDecimal.valueOf(100))
                            .divide(maxRev, 0, RoundingMode.HALF_UP)
                            .intValue()
            ));
        }
        summary.setMonthlySales(monthly);

        List<ProductPerformance> bestSellers = dashboardDAO.productSalesInRange(businessId, from, to).stream()
                .filter(p -> p.getUnitsSold() > 0)
                .sorted(Comparator.comparingInt(ProductPerformance::getUnitsSold).reversed()
                        .thenComparing(ProductPerformance::getRevenue, Comparator.reverseOrder()))
                .limit(5)
                .toList();
        summary.setBestSellers(bestSellers);

        summary.setRecentSales(saleDAO.list(businessId, null, null, null, 6));
        summary.setRecentPurchases(purchaseDAO.list(businessId, null, null, null, null, null, 6));
        summary.setLowStockProducts(productDAO.findLowStock(businessId).stream().limit(6).toList());
        summary.setInsights(insightService.generateInsights(businessId, 30).stream().limit(5).toList());

        return summary;
    }
}
