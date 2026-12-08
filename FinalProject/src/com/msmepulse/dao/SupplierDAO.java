package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.Supplier;
import com.msmepulse.model.SupplierPriceComparison;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAO {

    public long create(Supplier supplier) {
        String sql = """
                INSERT INTO suppliers (business_id, name, contact_person, email, phone, address, active)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, supplier.getBusinessId());
            ps.setString(2, supplier.getName());
            ps.setString(3, supplier.getContactPerson());
            ps.setString(4, supplier.getEmail());
            ps.setString(5, supplier.getPhone());
            ps.setString(6, supplier.getAddress());
            ps.setBoolean(7, supplier.isActive());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    supplier.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating supplier failed, no ID obtained.");
        } catch (SQLException e) {
            throw new AppException("Unable to create supplier.", e);
        }
    }

    public boolean update(Supplier supplier, long businessId) {
        String sql = """
                UPDATE suppliers
                SET name = ?, contact_person = ?, email = ?, phone = ?, address = ?
                WHERE id = ? AND business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, supplier.getName());
            ps.setString(2, supplier.getContactPerson());
            ps.setString(3, supplier.getEmail());
            ps.setString(4, supplier.getPhone());
            ps.setString(5, supplier.getAddress());
            ps.setLong(6, supplier.getId());
            ps.setLong(7, businessId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AppException("Unable to update supplier.", e);
        }
    }

    public boolean setActive(long supplierId, long businessId, boolean active) {
        String sql = "UPDATE suppliers SET active = ? WHERE id = ? AND business_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setLong(2, supplierId);
            ps.setLong(3, businessId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AppException("Unable to update supplier status.", e);
        }
    }

    public Supplier findById(long supplierId, long businessId) {
        String sql = """
                SELECT id, business_id, name, contact_person, email, phone, address, active, created_at
                FROM suppliers
                WHERE id = ? AND business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, supplierId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load supplier.", e);
        }
    }

    public List<Supplier> listByBusiness(long businessId, String search, String statusFilter) {
        StringBuilder sql = new StringBuilder("""
                SELECT id, business_id, name, contact_person, email, phone, address, active, created_at
                FROM suppliers
                WHERE business_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(businessId);
        if (search != null && !search.isBlank()) {
            sql.append(" AND (name LIKE ? OR contact_person LIKE ? OR phone LIKE ? OR email LIKE ?) ");
            String pattern = "%" + search.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if ("ACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND active = TRUE ");
        } else if ("INACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND active = FALSE ");
        }
        sql.append(" ORDER BY active DESC, name ASC ");

        List<Supplier> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load suppliers.", e);
        }
    }

    /**
     * FR-24: Compare recorded purchase prices for the same product across suppliers.
     */
    public List<SupplierPriceComparison> findPriceComparisons(long businessId, Long productId) {
        StringBuilder sql = new StringBuilder("""
                SELECT pr.id AS product_id, pr.name AS product_name, pr.sku AS product_sku,
                       s.id AS supplier_id, s.name AS supplier_name,
                       MIN(pi.unit_cost) AS min_cost,
                       MAX(pi.unit_cost) AS max_cost,
                       ROUND(AVG(pi.unit_cost), 2) AS avg_cost,
                       COUNT(*) AS purchase_count,
                       MAX(p.purchase_date) AS last_purchase_date,
                       SUBSTRING_INDEX(GROUP_CONCAT(pi.unit_cost ORDER BY p.purchase_date DESC, pi.id DESC), ',', 1) AS latest_cost
                FROM purchase_items pi
                JOIN purchases p ON p.id = pi.purchase_id AND p.business_id = pi.business_id
                JOIN products pr ON pr.id = pi.product_id AND pr.business_id = pi.business_id
                JOIN suppliers s ON s.id = p.supplier_id AND s.business_id = p.business_id
                WHERE pi.business_id = ? AND p.status <> 'CANCELLED'
                """);
        List<Object> params = new ArrayList<>();
        params.add(businessId);
        if (productId != null) {
            sql.append(" AND pr.id = ? ");
            params.add(productId);
        }
        sql.append("""
                GROUP BY pr.id, pr.name, pr.sku, s.id, s.name
                ORDER BY pr.name ASC, latest_cost ASC
                """);

        List<SupplierPriceComparison> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SupplierPriceComparison row = new SupplierPriceComparison();
                    row.setProductId(rs.getLong("product_id"));
                    row.setProductName(rs.getString("product_name"));
                    row.setProductSku(rs.getString("product_sku"));
                    row.setSupplierId(rs.getLong("supplier_id"));
                    row.setSupplierName(rs.getString("supplier_name"));
                    row.setMinUnitCost(rs.getBigDecimal("min_cost"));
                    row.setMaxUnitCost(rs.getBigDecimal("max_cost"));
                    row.setAvgUnitCost(rs.getBigDecimal("avg_cost"));
                    row.setPurchaseCount(rs.getInt("purchase_count"));
                    String latestStr = rs.getString("latest_cost");
                    if (latestStr != null && !latestStr.isBlank()) {
                        row.setLatestUnitCost(new java.math.BigDecimal(latestStr));
                    }
                    Timestamp ts = rs.getTimestamp("last_purchase_date");
                    if (ts != null) {
                        row.setLastPurchaseDate(ts.toLocalDateTime());
                    }
                    results.add(row);
                }
            }
            return results;
        } catch (SQLException e) {
            throw new AppException("Unable to load supplier price comparison.", e);
        }
    }

    private Supplier mapRow(ResultSet rs) throws SQLException {
        Supplier s = new Supplier();
        s.setId(rs.getLong("id"));
        s.setBusinessId(rs.getLong("business_id"));
        s.setName(rs.getString("name"));
        s.setContactPerson(rs.getString("contact_person"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setAddress(rs.getString("address"));
        s.setActive(rs.getBoolean("active"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            s.setCreatedAt(ts.toLocalDateTime());
        }
        return s;
    }
}
