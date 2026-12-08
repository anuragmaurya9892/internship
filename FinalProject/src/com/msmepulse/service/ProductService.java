package com.msmepulse.service;

import com.msmepulse.dao.CategoryDAO;
import com.msmepulse.dao.ProductDAO;
import com.msmepulse.dao.StockMovementDAO;
import com.msmepulse.exception.AppException;
import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Category;
import com.msmepulse.model.Product;
import com.msmepulse.model.StockMovement;
import com.msmepulse.util.DBConnection;
import com.msmepulse.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProductService {
    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final StockMovementDAO stockMovementDAO = new StockMovementDAO();

    public long createProduct(long businessId, long userId, Product product) {
        validateProduct(businessId, product, true);
        product.setBusinessId(businessId);
        product.setActive(true);

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            long productId = productDAO.create(conn, product);

            if (product.getStockQuantity() > 0) {
                StockMovement opening = new StockMovement();
                opening.setBusinessId(businessId);
                opening.setProductId(productId);
                opening.setMovementType("OPENING");
                opening.setQuantityChange(product.getStockQuantity());
                opening.setReferenceType("PRODUCT");
                opening.setReferenceId(productId);
                opening.setNote("Initial opening stock on product creation");
                opening.setCreatedBy(userId);
                stockMovementDAO.insert(conn, opening);
            }

            conn.commit();
            return productId;
        } catch (DuplicateRecordException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to save product.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    public void updateProduct(long businessId, Product product) {
        Product existing = productDAO.findById(product.getId(), businessId);
        if (existing == null) {
            throw new ResourceNotFoundException("Product not found.");
        }
        validateProduct(businessId, product, false);

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            boolean updated = productDAO.update(conn, product, businessId);
            if (!updated) {
                throw new ResourceNotFoundException("Product not found.");
            }
            conn.commit();
        } catch (DuplicateRecordException | ResourceNotFoundException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to update product.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    public void setActive(long businessId, long productId, boolean active) {
        boolean updated = productDAO.setActive(productId, businessId, active);
        if (!updated) {
            throw new ResourceNotFoundException("Product not found.");
        }
    }

    public Product getProduct(long businessId, long productId) {
        Product p = productDAO.findById(productId, businessId);
        if (p == null) {
            throw new ResourceNotFoundException("Product not found.");
        }
        return p;
    }

    public List<Product> listProducts(long businessId, String search, Long categoryId,
                                      String statusFilter, boolean lowStockOnly,
                                      String sortBy, String sortDir, int page, int pageSize) {
        int offset = Math.max(0, (page - 1) * pageSize);
        return productDAO.listByBusiness(businessId, search, categoryId, statusFilter, lowStockOnly, sortBy, sortDir, pageSize, offset);
    }

    public int countProducts(long businessId, String search, Long categoryId, String statusFilter, boolean lowStockOnly) {
        return productDAO.countByBusiness(businessId, search, categoryId, statusFilter, lowStockOnly);
    }

    public List<Product> listActiveProducts(long businessId) {
        return productDAO.listActiveByBusiness(businessId);
    }

    public List<Category> listCategories(long businessId) {
        return categoryDAO.listActiveByBusiness(businessId);
    }

    public long createCategory(long businessId, String name) {
        String clean = ValidationUtil.trimToNull(name);
        if (clean == null || clean.length() < 2 || clean.length() > 100) {
            throw new ValidationException("Category name must be between 2 and 100 characters.");
        }
        Category c = new Category();
        c.setBusinessId(businessId);
        c.setName(clean);
        c.setActive(true);
        return categoryDAO.create(c);
    }

    public List<StockMovement> listMovements(long businessId, Long productId) {
        if (productId != null) {
            getProduct(businessId, productId);
            return stockMovementDAO.listByProduct(businessId, productId, 150);
        }
        return stockMovementDAO.listRecentByBusiness(businessId, 150);
    }

    private void validateProduct(long businessId, Product product, boolean isCreate) {
        Map<String, String> errors = new LinkedHashMap<>();

        String name = ValidationUtil.trimToNull(product.getName());
        String sku = ValidationUtil.trimToNull(product.getSku());
        product.setName(name);
        product.setSku(sku != null ? sku.toUpperCase() : null);
        product.setDescription(ValidationUtil.requireLength(ValidationUtil.trimToNull(product.getDescription()), 500));

        if (name == null || name.length() < 2 || name.length() > 150) {
            errors.put("name", "Product name must be between 2 and 150 characters.");
        }
        if (!ValidationUtil.isValidSku(product.getSku())) {
            errors.put("sku", "SKU must be 2–80 characters (letters, numbers, hyphen, underscore, dot).");
        }
        if (product.getCategoryId() != null) {
            Category cat = categoryDAO.findById(product.getCategoryId(), businessId);
            if (cat == null) {
                errors.put("categoryId", "Selected category does not exist.");
            }
        }
        if (!ValidationUtil.isNonNegative(product.getPurchasePrice())) {
            errors.put("purchasePrice", "Purchase price must be 0 or greater.");
        }
        if (!ValidationUtil.isNonNegative(product.getSellingPrice())) {
            errors.put("sellingPrice", "Selling price must be 0 or greater.");
        }
        if (isCreate && product.getStockQuantity() < 0) {
            errors.put("stockQuantity", "Initial stock cannot be negative.");
        }
        if (product.getMinimumStock() < 0) {
            errors.put("minimumStock", "Minimum stock threshold cannot be negative.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted product fields.", errors);
        }
    }
}
