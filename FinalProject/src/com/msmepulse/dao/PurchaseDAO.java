package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.Purchase;
import com.msmepulse.model.PurchaseItem;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PurchaseDAO {

    public long insertHeader(Connection conn, Purchase purchase) throws SQLException {
        String sql = """
                INSERT INTO purchases
                  (business_id, supplier_id, purchase_number, purchase_date, status, total_amount, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, purchase.getBusinessId());
            ps.setLong(2, purchase.getSupplierId());
            ps.setString(3, purchase.getPurchaseNumber());
            ps.setTimestamp(4, Timestamp.valueOf(purchase.getPurchaseDate()));
            ps.setString(5, purchase.getStatus() != null ? purchase.getStatus() : "DRAFT");
            ps.setBigDecimal(6, purchase.getTotalAmount());
            ps.setLong(7, purchase.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    purchase.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating purchase header failed, no ID obtained.");
        }
    }

    public long insertItem(Connection conn, PurchaseItem item) throws SQLException {
        String sql = """
                INSERT INTO purchase_items
                  (business_id, purchase_id, product_id, quantity, unit_cost, line_total)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, item.getBusinessId());
            ps.setLong(2, item.getPurchaseId());
            ps.setLong(3, item.getProductId());
            ps.setInt(4, item.getQuantity());
            ps.setBigDecimal(5, item.getUnitCost());
            ps.setBigDecimal(6, item.getLineTotal());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    item.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating purchase item failed, no ID obtained.");
        }
    }

    public Purchase findById(long purchaseId, long businessId) {
        try (Connection conn = DBConnection.getConnection()) {
            return loadPurchase(conn, purchaseId, businessId, false);
        } catch (SQLException e) {
            throw new AppException("Unable to load purchase details.", e);
        }
    }

    public Purchase findByIdForUpdate(Connection conn, long purchaseId, long businessId) throws SQLException {
        return loadPurchase(conn, purchaseId, businessId, true);
    }

    private Purchase loadPurchase(Connection conn, long purchaseId, long businessId, boolean forUpdate) throws SQLException {
        String headerSql = """
                SELECT p.id, p.business_id, p.supplier_id, s.name AS supplier_name,
                       p.purchase_number, p.purchase_date, p.status, p.total_amount,
                       p.created_by, u.full_name AS created_by_name, p.received_at, p.created_at
                FROM purchases p
                JOIN suppliers s ON s.id = p.supplier_id AND s.business_id = p.business_id
                LEFT JOIN users u ON u.id = p.created_by
                WHERE p.id = ? AND p.business_id = ?
                """ + (forUpdate ? " FOR UPDATE" : "");

        String itemsSql = """
                SELECT pi.id, pi.business_id, pi.purchase_id, pi.product_id,
                       pr.name AS product_name, pr.sku AS product_sku,
                       pi.quantity, pi.unit_cost, pi.line_total
                FROM purchase_items pi
                JOIN products pr ON pr.id = pi.product_id AND pr.business_id = pi.business_id
                WHERE pi.purchase_id = ? AND pi.business_id = ?
                ORDER BY pi.id ASC
                """;

        Purchase purchase;
        try (PreparedStatement ps = conn.prepareStatement(headerSql)) {
            ps.setLong(1, purchaseId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                purchase = mapHeader(rs);
            }
        }
        List<PurchaseItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(itemsSql)) {
            ps.setLong(1, purchaseId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItem(rs));
                }
            }
        }
        purchase.setItems(items);
        purchase.setItemCount(items.size());
        return purchase;
    }

    public int markReceived(Connection conn, long purchaseId, long businessId, LocalDateTime receivedAt) throws SQLException {
        String sql = """
                UPDATE purchases
                SET status = 'RECEIVED', received_at = ?
                WHERE id = ? AND business_id = ? AND status = 'DRAFT'
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(receivedAt));
            ps.setLong(2, purchaseId);
            ps.setLong(3, businessId);
            return ps.executeUpdate();
        }
    }

    public int markCancelled(Connection conn, long purchaseId, long businessId) throws SQLException {
        String sql = """
                UPDATE purchases
                SET status = 'CANCELLED'
                WHERE id = ? AND business_id = ? AND status = 'DRAFT'
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, purchaseId);
            ps.setLong(2, businessId);
            return ps.executeUpdate();
        }
    }

    public List<Purchase> list(long businessId, LocalDate from, LocalDate to,
                               String status, Long supplierId, String search, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.id, p.business_id, p.supplier_id, s.name AS supplier_name,
                       p.purchase_number, p.purchase_date, p.status, p.total_amount,
                       p.created_by, u.full_name AS created_by_name, p.received_at, p.created_at,
                       (SELECT COUNT(*) FROM purchase_items pi WHERE pi.purchase_id = p.id AND pi.business_id = p.business_id) AS item_count
                FROM purchases p
                JOIN suppliers s ON s.id = p.supplier_id AND s.business_id = p.business_id
                LEFT JOIN users u ON u.id = p.created_by
                WHERE p.business_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(businessId);

        if (from != null) {
            sql.append(" AND p.purchase_date >= ? ");
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }
        if (to != null) {
            sql.append(" AND p.purchase_date < ? ");
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND p.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        if (supplierId != null) {
            sql.append(" AND p.supplier_id = ? ");
            params.add(supplierId);
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (p.purchase_number LIKE ? OR s.name LIKE ?) ");
            String pattern = "%" + search.trim() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY p.purchase_date DESC, p.id DESC ");
        if (limit > 0) {
            sql.append(" LIMIT ? ");
            params.add(limit);
        }

        List<Purchase> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Purchase p = mapHeader(rs);
                    p.setItemCount(rs.getInt("item_count"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load purchases.", e);
        }
    }

    private Purchase mapHeader(ResultSet rs) throws SQLException {
        Purchase p = new Purchase();
        p.setId(rs.getLong("id"));
        p.setBusinessId(rs.getLong("business_id"));
        p.setSupplierId(rs.getLong("supplier_id"));
        p.setSupplierName(rs.getString("supplier_name"));
        p.setPurchaseNumber(rs.getString("purchase_number"));
        Timestamp pTs = rs.getTimestamp("purchase_date");
        if (pTs != null) {
            p.setPurchaseDate(pTs.toLocalDateTime());
        }
        p.setStatus(rs.getString("status"));
        p.setTotalAmount(rs.getBigDecimal("total_amount"));
        p.setCreatedBy(rs.getLong("created_by"));
        p.setCreatedByName(rs.getString("created_by_name"));
        Timestamp recTs = rs.getTimestamp("received_at");
        if (recTs != null) {
            p.setReceivedAt(recTs.toLocalDateTime());
        }
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            p.setCreatedAt(createdTs.toLocalDateTime());
        }
        return p;
    }

    private PurchaseItem mapItem(ResultSet rs) throws SQLException {
        PurchaseItem item = new PurchaseItem();
        item.setId(rs.getLong("id"));
        item.setBusinessId(rs.getLong("business_id"));
        item.setPurchaseId(rs.getLong("purchase_id"));
        item.setProductId(rs.getLong("product_id"));
        item.setProductName(rs.getString("product_name"));
        item.setProductSku(rs.getString("product_sku"));
        item.setQuantity(rs.getInt("quantity"));
        item.setUnitCost(rs.getBigDecimal("unit_cost"));
        item.setLineTotal(rs.getBigDecimal("line_total"));
        return item;
    }
}
