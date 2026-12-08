package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.DashboardSummary;
import com.msmepulse.model.MonthlySalesPoint;
import com.msmepulse.model.ProductPerformance;
import com.msmepulse.model.SalesPeriodSummary;
import com.msmepulse.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardDAO {
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yyyy");

    public void loadFinancialSummary(long businessId, LocalDate from, LocalDate to, DashboardSummary target) {
        String salesSql = """
                SELECT COUNT(DISTINCT s.id) AS sale_count,
                       COALESCE(SUM(si.line_total), 0) AS revenue,
                       COALESCE(SUM(si.quantity * si.unit_cost_snapshot), 0) AS cogs
                FROM sales s
                JOIN sale_items si ON si.sale_id = s.id AND si.business_id = s.business_id
                WHERE s.business_id = ? AND s.status = 'COMPLETED'
                  AND s.sale_date >= ? AND s.sale_date < ?
                """;
        String expensesSql = """
                SELECT COALESCE(SUM(amount), 0) AS total_expenses
                FROM expenses
                WHERE business_id = ? AND expense_date >= ? AND expense_date <= ?
                """;
        String purchasesSql = """
                SELECT COALESCE(SUM(CASE WHEN status = 'RECEIVED' THEN total_amount ELSE 0 END), 0) AS received_total,
                       SUM(CASE WHEN status = 'DRAFT' THEN 1 ELSE 0 END) AS draft_count
                FROM purchases
                WHERE business_id = ? AND purchase_date >= ? AND purchase_date < ?
                """;

        Timestamp fromTs = Timestamp.valueOf(from.atStartOfDay());
        Timestamp toTs = Timestamp.valueOf(to.plusDays(1).atStartOfDay());

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(salesSql)) {
                ps.setLong(1, businessId);
                ps.setTimestamp(2, fromTs);
                ps.setTimestamp(3, toTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        target.setSalesCount(rs.getInt("sale_count"));
                        target.setSalesRevenue(nonNull(rs.getBigDecimal("revenue")));
                        target.setCostOfGoodsSold(nonNull(rs.getBigDecimal("cogs")));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(expensesSql)) {
                ps.setLong(1, businessId);
                ps.setDate(2, Date.valueOf(from));
                ps.setDate(3, Date.valueOf(to));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        target.setOperatingExpenses(nonNull(rs.getBigDecimal("total_expenses")));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(purchasesSql)) {
                ps.setLong(1, businessId);
                ps.setTimestamp(2, fromTs);
                ps.setTimestamp(3, toTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        target.setReceivedPurchasesTotal(nonNull(rs.getBigDecimal("received_total")));
                        target.setDraftPurchaseCount(rs.getInt("draft_count"));
                    }
                }
            }

            BigDecimal grossProfit = target.getSalesRevenue().subtract(target.getCostOfGoodsSold());
            target.setGrossProfit(grossProfit);
            target.setEstimatedOperatingProfit(grossProfit.subtract(target.getOperatingExpenses()));
        } catch (SQLException e) {
            throw new AppException("Unable to load financial summary.", e);
        }
    }

    public void loadProductCounts(long businessId, DashboardSummary target) {
        String sql = """
                SELECT COUNT(*) AS total_count,
                       SUM(CASE WHEN active = TRUE THEN 1 ELSE 0 END) AS active_count,
                       SUM(CASE WHEN active = TRUE AND stock_quantity <= minimum_stock THEN 1 ELSE 0 END) AS low_stock_count,
                       SUM(CASE WHEN active = TRUE AND stock_quantity = 0 THEN 1 ELSE 0 END) AS out_of_stock_count
                FROM products
                WHERE business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    target.setTotalProductCount(rs.getInt("total_count"));
                    target.setActiveProductCount(rs.getInt("active_count"));
                    target.setLowStockCount(rs.getInt("low_stock_count"));
                    target.setOutOfStockCount(rs.getInt("out_of_stock_count"));
                }
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load product counts.", e);
        }
    }

    public List<MonthlySalesPoint> monthlySales(long businessId, int monthsBack, LocalDate anchorDate) {
        YearMonth endYm = YearMonth.from(anchorDate);
        YearMonth startYm = endYm.minusMonths(Math.max(1, monthsBack) - 1L);
        LocalDate startDate = startYm.atDay(1);
        LocalDate endDate = endYm.atEndOfMonth();

        String sql = """
                SELECT DATE_FORMAT(s.sale_date, '%Y-%m') AS ym,
                       COUNT(DISTINCT s.id) AS sale_count,
                       COALESCE(SUM(si.line_total), 0) AS revenue
                FROM sales s
                JOIN sale_items si ON si.sale_id = s.id AND si.business_id = s.business_id
                WHERE s.business_id = ? AND s.status = 'COMPLETED'
                  AND s.sale_date >= ? AND s.sale_date < ?
                GROUP BY ym
                ORDER BY ym ASC
                """;

        Map<String, MonthlySalesPoint> byKey = new HashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            ps.setTimestamp(2, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String key = rs.getString("ym");
                    byKey.put(key, new MonthlySalesPoint(
                            key,
                            YearMonth.parse(key).format(MONTH_LABEL),
                            rs.getInt("sale_count"),
                            nonNull(rs.getBigDecimal("revenue"))
                    ));
                }
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load monthly sales trend.", e);
        }

        List<MonthlySalesPoint> points = new ArrayList<>();
        YearMonth cursor = startYm;
        while (!cursor.isAfter(endYm)) {
            String key = cursor.toString();
            points.add(byKey.getOrDefault(key, new MonthlySalesPoint(key, cursor.format(MONTH_LABEL), 0, BigDecimal.ZERO)));
            cursor = cursor.plusMonths(1);
        }
        return points;
    }

    public List<ProductPerformance> productSalesInRange(long businessId, LocalDate from, LocalDate to) {
        // Note: LEFT JOIN with filter on sales needs s.id IS NOT NULL inside SUM to avoid counting out-of-range sale_items
        String accurateSql = """
                SELECT p.id AS product_id, p.name AS product_name, p.sku, c.name AS category_name,
                       p.stock_quantity, p.minimum_stock,
                       COALESCE(SUM(CASE WHEN s.id IS NOT NULL THEN si.quantity ELSE 0 END), 0) AS units_sold,
                       COALESCE(SUM(CASE WHEN s.id IS NOT NULL THEN si.line_total ELSE 0 END), 0) AS revenue,
                       COALESCE(SUM(CASE WHEN s.id IS NOT NULL THEN si.quantity * si.unit_cost_snapshot ELSE 0 END), 0) AS cogs
                FROM products p
                LEFT JOIN categories c ON c.id = p.category_id AND c.business_id = p.business_id
                LEFT JOIN sale_items si ON si.product_id = p.id AND si.business_id = p.business_id
                LEFT JOIN sales s ON s.id = si.sale_id AND s.business_id = si.business_id
                      AND s.status = 'COMPLETED'
                      AND s.sale_date >= ? AND s.sale_date < ?
                WHERE p.business_id = ?
                GROUP BY p.id, p.name, p.sku, c.name, p.stock_quantity, p.minimum_stock
                """;
        List<ProductPerformance> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(accurateSql)) {
            ps.setTimestamp(1, Timestamp.valueOf(from.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            ps.setLong(3, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductPerformance pp = new ProductPerformance();
                    pp.setProductId(rs.getLong("product_id"));
                    pp.setProductName(rs.getString("product_name"));
                    pp.setSku(rs.getString("sku"));
                    pp.setCategoryName(rs.getString("category_name"));
                    pp.setCurrentStock(rs.getInt("stock_quantity"));
                    pp.setMinimumStock(rs.getInt("minimum_stock"));
                    pp.setUnitsSold(rs.getInt("units_sold"));
                    BigDecimal rev = nonNull(rs.getBigDecimal("revenue"));
                    BigDecimal cogs = nonNull(rs.getBigDecimal("cogs"));
                    pp.setRevenue(rev);
                    pp.setCogs(cogs);
                    pp.setGrossProfit(rev.subtract(cogs));
                    list.add(pp);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load product sales metrics.", e);
        }
    }

    public List<SalesPeriodSummary> salesByPeriod(long businessId, LocalDate from, LocalDate to, String groupBy) {
        String bucketExpr = switch (groupBy == null ? "DAILY" : groupBy.toUpperCase()) {
            case "WEEKLY" -> "DATE_FORMAT(s.sale_date, '%x-W%v')";
            case "MONTHLY" -> "DATE_FORMAT(s.sale_date, '%Y-%m')";
            default -> "DATE_FORMAT(s.sale_date, '%Y-%m-%d')";
        };
        String sql = "SELECT " + bucketExpr + " AS period_label, "
                + "COUNT(DISTINCT s.id) AS sale_count, "
                + "COALESCE(SUM(si.quantity), 0) AS units_sold, "
                + "COALESCE(SUM(si.line_total), 0) AS revenue, "
                + "COALESCE(SUM(si.quantity * si.unit_cost_snapshot), 0) AS cogs "
                + "FROM sales s "
                + "JOIN sale_items si ON si.sale_id = s.id AND si.business_id = s.business_id "
                + "WHERE s.business_id = ? AND s.status = 'COMPLETED' "
                + "  AND s.sale_date >= ? AND s.sale_date < ? "
                + "GROUP BY period_label "
                + "ORDER BY period_label ASC";

        List<SalesPeriodSummary> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            ps.setTimestamp(2, Timestamp.valueOf(from.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SalesPeriodSummary row = new SalesPeriodSummary();
                    row.setPeriodLabel(rs.getString("period_label"));
                    row.setSaleCount(rs.getInt("sale_count"));
                    row.setUnitsSold(rs.getInt("units_sold"));
                    BigDecimal rev = nonNull(rs.getBigDecimal("revenue"));
                    BigDecimal cogs = nonNull(rs.getBigDecimal("cogs"));
                    row.setRevenue(rev);
                    row.setCogs(cogs);
                    row.setGrossProfit(rev.subtract(cogs));
                    rows.add(row);
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new AppException("Unable to load period sales report.", e);
        }
    }

    public BigDecimal sumRevenueInRange(long businessId, LocalDate from, LocalDate to) {
        String sql = """
                SELECT COALESCE(SUM(si.line_total), 0)
                FROM sales s
                JOIN sale_items si ON si.sale_id = s.id AND si.business_id = s.business_id
                WHERE s.business_id = ? AND s.status = 'COMPLETED'
                  AND s.sale_date >= ? AND s.sale_date < ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            ps.setTimestamp(2, Timestamp.valueOf(from.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? nonNull(rs.getBigDecimal(1)) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to calculate sales revenue.", e);
        }
    }

    /**
     * Fetches ordered purchase unit cost history per product+supplier for price-change insight detection.
     */
    public List<PurchaseCostRecord> purchaseCostHistory(long businessId) {
        String sql = """
                SELECT pr.id AS product_id, pr.name AS product_name, pr.sku AS product_sku,
                       s.id AS supplier_id, s.name AS supplier_name,
                       pi.unit_cost, p.purchase_date
                FROM purchase_items pi
                JOIN purchases p ON p.id = pi.purchase_id AND p.business_id = pi.business_id
                JOIN products pr ON pr.id = pi.product_id AND pr.business_id = pi.business_id
                JOIN suppliers s ON s.id = p.supplier_id AND s.business_id = p.business_id
                WHERE pi.business_id = ? AND p.status <> 'CANCELLED'
                ORDER BY pr.id ASC, s.id ASC, p.purchase_date ASC, pi.id ASC
                """;
        List<PurchaseCostRecord> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PurchaseCostRecord(
                            rs.getLong("product_id"),
                            rs.getString("product_name"),
                            rs.getString("product_sku"),
                            rs.getLong("supplier_id"),
                            rs.getString("supplier_name"),
                            nonNull(rs.getBigDecimal("unit_cost"))
                    ));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to analyze purchase cost history.", e);
        }
    }

    public record PurchaseCostRecord(
            long productId,
            String productName,
            String productSku,
            long supplierId,
            String supplierName,
            BigDecimal unitCost
    ) {}

    private BigDecimal nonNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
