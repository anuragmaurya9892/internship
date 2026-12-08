package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.Sale;
import com.msmepulse.model.SaleItem;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class SaleDAO {

    public long insertHeader(Connection conn, Sale sale) throws SQLException {
        String sql = """
                INSERT INTO sales
                  (business_id, sale_number, sale_date, subtotal, total_amount, status, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, sale.getBusinessId());
            ps.setString(2, sale.getSaleNumber());
            ps.setTimestamp(3, Timestamp.valueOf(sale.getSaleDate()));
            ps.setBigDecimal(4, sale.getSubtotal());
            ps.setBigDecimal(5, sale.getTotalAmount());
            ps.setString(6, sale.getStatus() != null ? sale.getStatus() : "COMPLETED");
            ps.setLong(7, sale.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    sale.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating sale header failed, no ID obtained.");
        }
    }

    public long insertItem(Connection conn, SaleItem item) throws SQLException {
        String sql = """
                INSERT INTO sale_items
                  (business_id, sale_id, product_id, quantity, unit_price, unit_cost_snapshot, line_total)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, item.getBusinessId());
            ps.setLong(2, item.getSaleId());
            ps.setLong(3, item.getProductId());
            ps.setInt(4, item.getQuantity());
            ps.setBigDecimal(5, item.getUnitPrice());
            ps.setBigDecimal(6, item.getUnitCostSnapshot());
            ps.setBigDecimal(7, item.getLineTotal());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    item.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating sale item failed, no ID obtained.");
        }
    }

    public Sale findById(long saleId, long businessId) {
        String headerSql = """
                SELECT s.id, s.business_id, s.sale_number, s.sale_date, s.subtotal, s.total_amount,
                       s.status, s.created_by, u.full_name AS created_by_name, s.created_at
                FROM sales s
                LEFT JOIN users u ON u.id = s.created_by
                WHERE s.id = ? AND s.business_id = ?
                """;
        String itemsSql = """
                SELECT si.id, si.business_id, si.sale_id, si.product_id,
                       p.name AS product_name, p.sku AS product_sku,
                       si.quantity, si.unit_price, si.unit_cost_snapshot, si.line_total
                FROM sale_items si
                JOIN products p ON p.id = si.product_id AND p.business_id = si.business_id
                WHERE si.sale_id = ? AND si.business_id = ?
                ORDER BY si.id ASC
                """;
        try (Connection conn = DBConnection.getConnection()) {
            Sale sale;
            try (PreparedStatement ps = conn.prepareStatement(headerSql)) {
                ps.setLong(1, saleId);
                ps.setLong(2, businessId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    sale = mapHeader(rs);
                }
            }
            List<SaleItem> items = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(itemsSql)) {
                ps.setLong(1, saleId);
                ps.setLong(2, businessId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(mapItem(rs));
                    }
                }
            }
            sale.setItems(items);
            sale.setItemCount(items.size());
            return sale;
        } catch (SQLException e) {
            throw new AppException("Unable to load sale details.", e);
        }
    }

    public List<Sale> list(long businessId, LocalDate from, LocalDate to, String search, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT s.id, s.business_id, s.sale_number, s.sale_date, s.subtotal, s.total_amount,
                       s.status, s.created_by, u.full_name AS created_by_name, s.created_at,
                       (SELECT COUNT(*) FROM sale_items si WHERE si.sale_id = s.id AND si.business_id = s.business_id) AS item_count
                FROM sales s
                LEFT JOIN users u ON u.id = s.created_by
                WHERE s.business_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(businessId);

        if (from != null) {
            sql.append(" AND s.sale_date >= ? ");
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }
        if (to != null) {
            sql.append(" AND s.sale_date < ? ");
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }
        if (search != null && !search.isBlank()) {
            sql.append("""
                     AND (s.sale_number LIKE ? OR EXISTS (
                         SELECT 1 FROM sale_items si
                         JOIN products p ON p.id = si.product_id
                         WHERE si.sale_id = s.id AND si.business_id = s.business_id
                           AND (p.name LIKE ? OR p.sku LIKE ?)
                     ))
                    """);
            String pattern = "%" + search.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY s.sale_date DESC, s.id DESC ");
        if (limit > 0) {
            sql.append(" LIMIT ? ");
            params.add(limit);
        }

        List<Sale> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Sale s = mapHeader(rs);
                    s.setItemCount(rs.getInt("item_count"));
                    list.add(s);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load sales history.", e);
        }
    }

    private Sale mapHeader(ResultSet rs) throws SQLException {
        Sale s = new Sale();
        s.setId(rs.getLong("id"));
        s.setBusinessId(rs.getLong("business_id"));
        s.setSaleNumber(rs.getString("sale_number"));
        Timestamp saleTs = rs.getTimestamp("sale_date");
        if (saleTs != null) {
            s.setSaleDate(saleTs.toLocalDateTime());
        }
        s.setSubtotal(rs.getBigDecimal("subtotal"));
        s.setTotalAmount(rs.getBigDecimal("total_amount"));
        s.setStatus(rs.getString("status"));
        s.setCreatedBy(rs.getLong("created_by"));
        s.setCreatedByName(rs.getString("created_by_name"));
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            s.setCreatedAt(createdTs.toLocalDateTime());
        }
        return s;
    }

    private SaleItem mapItem(ResultSet rs) throws SQLException {
        SaleItem item = new SaleItem();
        item.setId(rs.getLong("id"));
        item.setBusinessId(rs.getLong("business_id"));
        item.setSaleId(rs.getLong("sale_id"));
        item.setProductId(rs.getLong("product_id"));
        item.setProductName(rs.getString("product_name"));
        item.setProductSku(rs.getString("product_sku"));
        item.setQuantity(rs.getInt("quantity"));
        item.setUnitPrice(rs.getBigDecimal("unit_price"));
        item.setUnitCostSnapshot(rs.getBigDecimal("unit_cost_snapshot"));
        item.setLineTotal(rs.getBigDecimal("line_total"));
        return item;
    }
}
