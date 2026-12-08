package com.msmepulse.service;

import com.msmepulse.dao.ProductDAO;
import com.msmepulse.dao.PurchaseDAO;
import com.msmepulse.dao.StockMovementDAO;
import com.msmepulse.dao.SupplierDAO;
import com.msmepulse.exception.AppException;
import com.msmepulse.exception.InvalidStateTransitionException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Product;
import com.msmepulse.model.Purchase;
import com.msmepulse.model.PurchaseItem;
import com.msmepulse.model.StockMovement;
import com.msmepulse.model.Supplier;
import com.msmepulse.util.DBConnection;
import com.msmepulse.util.DateUtil;
import com.msmepulse.util.ValidationUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class PurchaseService {
    private static final DateTimeFormatter NUM_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final AtomicInteger SEQUENCE = new AtomicInteger(100);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PurchaseDAO purchaseDAO = new PurchaseDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final StockMovementDAO stockMovementDAO = new StockMovementDAO();

    public record PurchaseLineRequest(long productId, int quantity, BigDecimal unitCost) {}

    /**
     * Creates a purchase in DRAFT status without modifying product stock.
     */
    public Purchase createDraftPurchase(long businessId, long userId, long supplierId,
                                        List<PurchaseLineRequest> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new ValidationException("A purchase order must contain at least one product line.");
        }

        Supplier supplier = supplierDAO.findById(supplierId, businessId);
        if (supplier == null || !supplier.isActive()) {
            throw new ValidationException("Please select an active supplier.");
        }

        List<PurchaseItem> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (PurchaseLineRequest line : lines) {
            if (line == null || line.productId() <= 0) {
                throw new ValidationException("Invalid product in purchase order.");
            }
            if (line.quantity() <= 0) {
                throw new ValidationException("Purchase quantity must be a positive whole number.");
            }
            if (!ValidationUtil.isNonNegative(line.unitCost())) {
                throw new ValidationException("Unit cost must be 0 or greater.");
            }
            Product product = productDAO.findById(line.productId(), businessId);
            if (product == null) {
                throw new ResourceNotFoundException("Selected product does not exist in your business.");
            }

            BigDecimal cost = line.unitCost().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = cost.multiply(BigDecimal.valueOf(line.quantity())).setScale(2, RoundingMode.HALF_UP);

            PurchaseItem item = new PurchaseItem();
            item.setBusinessId(businessId);
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setProductSku(product.getSku());
            item.setQuantity(line.quantity());
            item.setUnitCost(cost);
            item.setLineTotal(lineTotal);
            items.add(item);

            totalAmount = totalAmount.add(lineTotal);
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            LocalDateTime now = DateUtil.now();
            Purchase purchase = new Purchase();
            purchase.setBusinessId(businessId);
            purchase.setSupplierId(supplierId);
            purchase.setSupplierName(supplier.getName());
            purchase.setPurchaseNumber(generatePurchaseNumber(now));
            purchase.setPurchaseDate(now);
            purchase.setStatus("DRAFT");
            purchase.setTotalAmount(totalAmount);
            purchase.setCreatedBy(userId);

            long purchaseId = purchaseDAO.insertHeader(conn, purchase);
            for (PurchaseItem item : items) {
                item.setPurchaseId(purchaseId);
                purchaseDAO.insertItem(conn, item);
            }

            conn.commit();
            purchase.setItems(items);
            purchase.setItemCount(items.size());
            return purchase;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to save draft purchase.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    /**
     * Transactionally transitions a DRAFT purchase to RECEIVED, locks product rows in ascending ID order,
     * increases stock exactly once, and records PURCHASE_RECEIPT stock movements.
     */
    public Purchase receivePurchase(long businessId, long userId, long purchaseId) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Purchase purchase = purchaseDAO.findByIdForUpdate(conn, purchaseId, businessId);
            if (purchase == null) {
                throw new ResourceNotFoundException("Purchase order not found.");
            }
            if (!"DRAFT".equalsIgnoreCase(purchase.getStatus())) {
                throw new InvalidStateTransitionException(
                        "Purchase " + purchase.getPurchaseNumber() + " is already " + purchase.getStatus()
                                + " and cannot be received again."
                );
            }
            if (purchase.getItems().isEmpty()) {
                throw new ValidationException("Cannot receive a purchase with no line items.");
            }

            List<PurchaseItem> sortedItems = purchase.getItems().stream()
                    .sorted(Comparator.comparingLong(PurchaseItem::getProductId))
                    .toList();

            for (PurchaseItem item : sortedItems) {
                Product product = productDAO.findByIdForUpdate(conn, item.getProductId(), businessId);
                if (product == null) {
                    throw new ResourceNotFoundException("Product referenced in purchase no longer exists.");
                }
                int updated = productDAO.incrementStock(conn, item.getProductId(), businessId, item.getQuantity());
                if (updated != 1) {
                    throw new AppException("Unable to update stock for product " + product.getSku());
                }

                StockMovement movement = new StockMovement();
                movement.setBusinessId(businessId);
                movement.setProductId(item.getProductId());
                movement.setMovementType("PURCHASE_RECEIPT");
                movement.setQuantityChange(item.getQuantity());
                movement.setReferenceType("PURCHASE");
                movement.setReferenceId(purchaseId);
                movement.setNote("Received purchase " + purchase.getPurchaseNumber() + " from " + purchase.getSupplierName());
                movement.setCreatedBy(userId);
                stockMovementDAO.insert(conn, movement);
            }

            LocalDateTime receivedAt = DateUtil.now();
            int headerUpdated = purchaseDAO.markReceived(conn, purchaseId, businessId, receivedAt);
            if (headerUpdated != 1) {
                throw new InvalidStateTransitionException("Purchase could not be marked RECEIVED.");
            }

            conn.commit();
            purchase.setStatus("RECEIVED");
            purchase.setReceivedAt(receivedAt);
            return purchase;
        } catch (ResourceNotFoundException | InvalidStateTransitionException | ValidationException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to receive purchase. No stock changes were committed.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    /**
     * Cancels a DRAFT purchase without affecting inventory.
     */
    public void cancelPurchase(long businessId, long purchaseId) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            Purchase purchase = purchaseDAO.findByIdForUpdate(conn, purchaseId, businessId);
            if (purchase == null) {
                throw new ResourceNotFoundException("Purchase order not found.");
            }
            if (!"DRAFT".equalsIgnoreCase(purchase.getStatus())) {
                throw new InvalidStateTransitionException(
                        "Only DRAFT purchases can be cancelled. Current status: " + purchase.getStatus()
                );
            }
            int updated = purchaseDAO.markCancelled(conn, purchaseId, businessId);
            if (updated != 1) {
                throw new InvalidStateTransitionException("Purchase could not be cancelled.");
            }
            conn.commit();
        } catch (ResourceNotFoundException | InvalidStateTransitionException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to cancel purchase.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }
    }

    public Purchase getPurchase(long businessId, long purchaseId) {
        Purchase p = purchaseDAO.findById(purchaseId, businessId);
        if (p == null) {
            throw new ResourceNotFoundException("Purchase order not found.");
        }
        return p;
    }

    public List<Purchase> listPurchases(long businessId, LocalDate from, LocalDate to,
                                        String status, Long supplierId, String search) {
        return purchaseDAO.list(businessId, from, to, status, supplierId, search, 0);
    }

    private String generatePurchaseNumber(LocalDateTime now) {
        int seq = SEQUENCE.updateAndGet(v -> v >= 999 ? 100 : v + 1);
        int rnd = RANDOM.nextInt(900) + 100;
        return "PUR-" + now.format(NUM_DATE) + "-" + seq + rnd;
    }
}
