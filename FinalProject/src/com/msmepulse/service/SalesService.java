package com.msmepulse.service;

import com.msmepulse.dao.ProductDAO;
import com.msmepulse.dao.SaleDAO;
import com.msmepulse.dao.StockMovementDAO;
import com.msmepulse.exception.AppException;
import com.msmepulse.exception.InsufficientStockException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Product;
import com.msmepulse.model.Sale;
import com.msmepulse.model.SaleItem;
import com.msmepulse.model.StockMovement;
import com.msmepulse.util.DBConnection;
import com.msmepulse.util.DateUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

public class SalesService {
    private static final DateTimeFormatter NUM_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final AtomicInteger SEQUENCE = new AtomicInteger(100);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ProductDAO productDAO = new ProductDAO();
    private final SaleDAO saleDAO = new SaleDAO();
    private final StockMovementDAO stockMovementDAO = new StockMovementDAO();

    public record SaleLineRequest(long productId, int quantity) {}

    public record StockCheckResult(
            long productId,
            String productName,
            String sku,
            int availableStock,
            int requestedQuantity,
            boolean sufficient,
            boolean active,
            BigDecimal unitPrice
    ) {}

    /**
     * Transactional sale creation with ascending product-ID row locking (SELECT ... FOR UPDATE)
     * and guarded stock decrement to prevent overselling and deadlocks under concurrency.
     */
    public Sale createSale(long businessId, long userId, List<SaleLineRequest> lines) {
        if (businessId <= 0 || userId <= 0) {
            throw new ValidationException("Authenticated business session is required.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new ValidationException("A sale must contain at least one product line.");
        }

        // Aggregate quantities by productId in ascending productId order (consistent lock order)
        TreeMap<Long, Integer> aggregated = new TreeMap<>();
        for (SaleLineRequest line : lines) {
            if (line == null || line.productId() <= 0) {
                throw new ValidationException("Invalid product selection in sale.");
            }
            if (line.quantity() <= 0) {
                throw new ValidationException("Sale quantity must be a positive whole number.");
            }
            aggregated.merge(line.productId(), line.quantity(), Integer::sum);
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            List<SaleItem> preparedItems = new ArrayList<>();
            BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

            // Lock products in consistent ascending productId order and verify stock/active status
            for (Map.Entry<Long, Integer> entry : aggregated.entrySet()) {
                long productId = entry.getKey();
                int qty = entry.getValue();

                Product product = productDAO.findByIdForUpdate(conn, productId, businessId);
                if (product == null) {
                    throw new ResourceNotFoundException("Selected product does not exist in your business.");
                }
                if (!product.isActive()) {
                    throw new ValidationException("Product \"" + product.getName() + "\" is inactive and cannot be sold.");
                }
                if (product.getStockQuantity() < qty) {
                    throw new InsufficientStockException(
                            "Insufficient stock for \"" + product.getName() + "\" (SKU " + product.getSku()
                                    + "): requested " + qty + ", available " + product.getStockQuantity() + "."
                    );
                }

                BigDecimal unitPrice = product.getSellingPrice().setScale(2, RoundingMode.HALF_UP);
                BigDecimal unitCostSnapshot = product.getPurchasePrice().setScale(2, RoundingMode.HALF_UP);
                BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);

                SaleItem item = new SaleItem();
                item.setBusinessId(businessId);
                item.setProductId(productId);
                item.setProductName(product.getName());
                item.setProductSku(product.getSku());
                item.setQuantity(qty);
                item.setUnitPrice(unitPrice);
                item.setUnitCostSnapshot(unitCostSnapshot);
                item.setLineTotal(lineTotal);
                preparedItems.add(item);

                subtotal = subtotal.add(lineTotal);
            }

            LocalDateTime now = DateUtil.now();
            Sale sale = new Sale();
            sale.setBusinessId(businessId);
            sale.setSaleNumber(generateSaleNumber(now));
            sale.setSaleDate(now);
            sale.setSubtotal(subtotal);
            sale.setTotalAmount(subtotal);
            sale.setStatus("COMPLETED");
            sale.setCreatedBy(userId);

            long saleId = saleDAO.insertHeader(conn, sale);

            for (SaleItem item : preparedItems) {
                item.setSaleId(saleId);
                saleDAO.insertItem(conn, item);

                int updated = productDAO.decrementStockGuarded(conn, item.getProductId(), businessId, item.getQuantity());
                if (updated != 1) {
                    throw new InsufficientStockException(
                            "Stock changed concurrently for \"" + item.getProductName() + "\". Sale was rolled back."
                    );
                }

                StockMovement movement = new StockMovement();
                movement.setBusinessId(businessId);
                movement.setProductId(item.getProductId());
                movement.setMovementType("SALE");
                movement.setQuantityChange(-item.getQuantity());
                movement.setReferenceType("SALE");
                movement.setReferenceId(saleId);
                movement.setNote("Sale " + sale.getSaleNumber());
                movement.setCreatedBy(userId);
                stockMovementDAO.insert(conn, movement);
            }

            conn.commit();
            sale.setItems(preparedItems);
            sale.setItemCount(preparedItems.size());
            return sale;
        } catch (ValidationException | InsufficientStockException | ResourceNotFoundException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Sale could not be recorded due to a database error. No stock was changed.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    public StockCheckResult checkStockAdvisory(long businessId, long productId, int requestedQuantity) {
        Product product = productDAO.findById(productId, businessId);
        if (product == null) {
            throw new ResourceNotFoundException("Product not found.");
        }
        boolean sufficient = product.isActive() && requestedQuantity > 0 && product.getStockQuantity() >= requestedQuantity;
        return new StockCheckResult(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getStockQuantity(),
                requestedQuantity,
                sufficient,
                product.isActive(),
                product.getSellingPrice()
        );
    }

    public Sale getSale(long businessId, long saleId) {
        Sale sale = saleDAO.findById(saleId, businessId);
        if (sale == null) {
            throw new ResourceNotFoundException("Sale record not found.");
        }
        return sale;
    }

    public List<Sale> listSales(long businessId, LocalDate from, LocalDate to, String search) {
        return saleDAO.list(businessId, from, to, search, 0);
    }

    private String generateSaleNumber(LocalDateTime now) {
        int seq = SEQUENCE.updateAndGet(v -> v >= 999 ? 100 : v + 1);
        int rnd = RANDOM.nextInt(900) + 100;
        return "SAL-" + now.format(NUM_DATE) + "-" + seq + rnd;
    }
}
