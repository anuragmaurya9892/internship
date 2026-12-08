package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.model.StockMovement;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class StockMovementDAO {

    public long insert(Connection conn, StockMovement movement) throws SQLException {
        String sql = """
                INSERT INTO stock_movements
                  (business_id, product_id, movement_type, quantity_change, reference_type, reference_id, note, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, movement.getBusinessId());
            ps.setLong(2, movement.getProductId());
            ps.setString(3, movement.getMovementType());
            ps.setInt(4, movement.getQuantityChange());
            ps.setString(5, movement.getReferenceType());
            if (movement.getReferenceId() != null) {
                ps.setLong(6, movement.getReferenceId());
            } else {
                ps.setNull(6, Types.BIGINT);
            }
            ps.setString(7, movement.getNote());
            ps.setLong(8, movement.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    movement.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating stock movement failed, no ID obtained.");
        }
    }

    public List<StockMovement> listByProduct(long businessId, long productId, int limit) {
        String sql = """
                SELECT sm.id, sm.business_id, sm.product_id, p.name AS product_name, p.sku AS product_sku,
                       sm.movement_type, sm.quantity_change, sm.reference_type, sm.reference_id,
                       sm.note, sm.created_by, u.full_name AS created_by_name, sm.created_at
                FROM stock_movements sm
                JOIN products p ON p.id = sm.product_id AND p.business_id = sm.business_id
                LEFT JOIN users u ON u.id = sm.created_by
                WHERE sm.business_id = ? AND sm.product_id = ?
                ORDER BY sm.created_at DESC, sm.id DESC
                LIMIT ?
                """;
        List<StockMovement> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            ps.setLong(2, productId);
            ps.setInt(3, limit > 0 ? limit : 100);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load stock movements.", e);
        }
    }

    public List<StockMovement> listRecentByBusiness(long businessId, int limit) {
        String sql = """
                SELECT sm.id, sm.business_id, sm.product_id, p.name AS product_name, p.sku AS product_sku,
                       sm.movement_type, sm.quantity_change, sm.reference_type, sm.reference_id,
                       sm.note, sm.created_by, u.full_name AS created_by_name, sm.created_at
                FROM stock_movements sm
                JOIN products p ON p.id = sm.product_id AND p.business_id = sm.business_id
                LEFT JOIN users u ON u.id = sm.created_by
                WHERE sm.business_id = ?
                ORDER BY sm.created_at DESC, sm.id DESC
                LIMIT ?
                """;
        List<StockMovement> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, businessId);
            ps.setInt(2, limit > 0 ? limit : 100);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Unable to load stock movements.", e);
        }
    }

    private StockMovement mapRow(ResultSet rs) throws SQLException {
        StockMovement m = new StockMovement();
        m.setId(rs.getLong("id"));
        m.setBusinessId(rs.getLong("business_id"));
        m.setProductId(rs.getLong("product_id"));
        m.setProductName(rs.getString("product_name"));
        m.setProductSku(rs.getString("product_sku"));
        m.setMovementType(rs.getString("movement_type"));
        m.setQuantityChange(rs.getInt("quantity_change"));
        m.setReferenceType(rs.getString("reference_type"));
        long refId = rs.getLong("reference_id");
        m.setReferenceId(rs.wasNull() ? null : refId);
        m.setNote(rs.getString("note"));
        m.setCreatedBy(rs.getLong("created_by"));
        m.setCreatedByName(rs.getString("created_by_name"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            m.setCreatedAt(ts.toLocalDateTime());
        }
        return m;
    }
}
