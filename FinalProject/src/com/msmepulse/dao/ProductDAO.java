package com.msmepulse.dao;

import com.msmepulse.exception.AppException;
import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.model.Product;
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

public class ProductDAO {

    public long create(Connection conn, Product product) throws SQLException {
        String sql = """
                INSERT INTO products
                  (business_id, category_id, name, sku, description, purchase_price, selling_price,
                   stock_quantity, minimum_stock, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, product.getBusinessId());
            if (product.getCategoryId() != null) {
                ps.setLong(2, product.getCategoryId());
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setString(3, product.getName());
            ps.setString(4, product.getSku());
            ps.setString(5, product.getDescription());
            ps.setBigDecimal(6, product.getPurchasePrice());
            ps.setBigDecimal(7, product.getSellingPrice());
            ps.setInt(8, product.getStockQuantity());
            ps.setInt(9, product.getMinimumStock());
            ps.setBoolean(10, product.isActive());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    product.setId(id);
                    return id;
                }
            }
            throw new SQLException("Creating product failed, no ID obtained.");
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState()) && e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("sku", "A product with this SKU already exists in your business.");
            }
            throw e;
        }
    }

    public boolean update(Connection conn, Product product, long businessId) throws SQLException {
        String sql = """
                UPDATE products
                SET category_id = ?, name = ?, sku = ?, description = ?,
                    purchase_price = ?, selling_price = ?, minimum_stock = ?
                WHERE id = ? AND business_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (product.getCategoryId() != null) {
                ps.setLong(1, product.getCategoryId());
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, product.getName());
            ps.setString(3, product.getSku());
            ps.setString(4, product.getDescription());
            ps.setBigDecimal(5, product.getPurchasePrice());
            ps.setBigDecimal(6, product.getSellingPrice());
            ps.setInt(7, product.getMinimumStock());
            ps.setLong(8, product.getId());
            ps.setLong(9, businessId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState()) && e.getErrorCode() == 1062) {
                throw new DuplicateRecordException("sku", "Another product with this SKU already exists.");
            }
            throw e;
        }
    }

    public boolean setActive(long productId, long businessId, boolean active) {
        String sql = "UPDATE products SET active = ? WHERE id = ? AND business_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setLong(2, productId);
            ps.setLong(3, businessId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AppException("Unable to update product status.", e);
        }
    }

    public Product findById(long productId, long businessId) {
        String sql = """
                SELECT p.id, p.business_id, p.category_id, c.name AS category_name, p.name, p.sku,
                       p.description, p.purchase_price, p.selling_price, p.stock_quantity,
                       p.minimum_stock, p.active, p.created_at
                FROM products p
                LEFT JOIN categories c ON c.id = p.category_id AND c.business_id = p.business_id
                WHERE p.id = ? AND p.business_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, productId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to load product.", e);
        }
    }

    public Product findByIdForUpdate(Connection conn, long productId, long businessId) throws SQLException {
        String sql = """
                SELECT p.id, p.business_id, p.category_id, NULL AS category_name, p.name, p.sku,
                       p.description, p.purchase_price, p.selling_price, p.stock_quantity,
                       p.minimum_stock, p.active, p.created_at
                FROM products p
                WHERE p.id = ? AND p.business_id = ?
                FOR UPDATE
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, productId);
            ps.setLong(2, businessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public int decrementStockGuarded(Connection conn, long productId, long businessId, int quantity) throws SQLException {
        String sql = """
                UPDATE products
                SET stock_quantity = stock_quantity - ?
                WHERE id = ? AND business_id = ? AND active = TRUE AND stock_quantity >= ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setLong(2, productId);
            ps.setLong(3, businessId);
            ps.setInt(4, quantity);
            return ps.executeUpdate();
        }
    }

    public int incrementStock(Connection conn, long productId, long businessId, int quantity) throws SQLException {
        String sql = """
                UPDATE products
                SET stock_quantity = stock_quantity + ?
                WHERE id = ? AND business_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setLong(2, productId);
            ps.setLong(3, businessId);
            return ps.executeUpdate();
        }
    }

    public List<Product> listByBusiness(long businessId, String search, Long categoryId,
                                        String statusFilter, boolean lowStockOnly,
                                        String sortBy, String sortDir, int limit, int offset) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.id, p.business_id, p.category_id, c.name AS category_name, p.name, p.sku,
                       p.description, p.purchase_price, p.selling_price, p.stock_quantity,
                       p.minimum_stock, p.active, p.created_at
                FROM products p
                LEFT JOIN categories c ON c.id = p.category_id AND c.business_id = p.business_id
                WHERE p.business_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(businessId);
        appendFilters(sql, params, search, categoryId, statusFilter, lowStockOnly);

        String orderCol = whitelistSortColumn(sortBy);
        String direction = "DESC".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        sql.append(" ORDER BY ").append(orderCol).append(" ").append(direction).append(", p.id ASC ");
        if (limit > 0) {
            sql.append(" LIMIT ? OFFSET ? ");
            params.add(limit);
            params.add(Math.max(0, offset));
        }

        List<Product> list = new ArrayList<>();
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
            throw new AppException("Unable to load products.", e);
        }
    }

    public int countByBusiness(long businessId, String search, Long categoryId,
                               String statusFilter, boolean lowStockOnly) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM products p WHERE p.business_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(businessId);
        appendFilters(sql, params, search, categoryId, statusFilter, lowStockOnly);
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new AppException("Unable to count products.", e);
        }
    }

    public List<Product> listActiveByBusiness(long businessId) {
        return listByBusiness(businessId, null, null, "ACTIVE", false, "name", "ASC", 0, 0);
    }

    public List<Product> listAllByBusiness(long businessId) {
        return listByBusiness(businessId, null, null, "ALL", false, "name", "ASC", 0, 0);
    }

    public List<Product> findLowStock(long businessId) {
        return listByBusiness(businessId, null, null, "ACTIVE", true, "stock", "ASC", 0, 0);
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String search,
                               Long categoryId, String statusFilter, boolean lowStockOnly) {
        if (search != null && !search.isBlank()) {
            sql.append(" AND (p.name LIKE ? OR p.sku LIKE ? OR p.description LIKE ?) ");
            String pattern = "%" + search.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (categoryId != null) {
            sql.append(" AND p.category_id = ? ");
            params.add(categoryId);
        }
        if ("ACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND p.active = TRUE ");
        } else if ("INACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND p.active = FALSE ");
        }
        if (lowStockOnly) {
            sql.append(" AND p.active = TRUE AND p.stock_quantity <= p.minimum_stock ");
        }
    }

    private String whitelistSortColumn(String sortBy) {
        if (sortBy == null) return "p.name";
        return switch (sortBy.toLowerCase()) {
            case "sku" -> "p.sku";
            case "stock" -> "p.stock_quantity";
            case "selling_price" -> "p.selling_price";
            case "purchase_price" -> "p.purchase_price";
            case "created_at" -> "p.created_at";
            default -> "p.name";
        };
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getLong("id"));
        p.setBusinessId(rs.getLong("business_id"));
        long catId = rs.getLong("category_id");
        p.setCategoryId(rs.wasNull() ? null : catId);
        p.setCategoryName(rs.getString("category_name"));
        p.setName(rs.getString("name"));
        p.setSku(rs.getString("sku"));
        p.setDescription(rs.getString("description"));
        p.setPurchasePrice(rs.getBigDecimal("purchase_price"));
        p.setSellingPrice(rs.getBigDecimal("selling_price"));
        p.setStockQuantity(rs.getInt("stock_quantity"));
        p.setMinimumStock(rs.getInt("minimum_stock"));
        p.setActive(rs.getBoolean("active"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            p.setCreatedAt(ts.toLocalDateTime());
        }
        return p;
    }
}
