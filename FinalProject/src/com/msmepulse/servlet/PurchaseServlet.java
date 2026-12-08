package com.msmepulse.servlet;

import com.msmepulse.exception.InvalidStateTransitionException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Purchase;
import com.msmepulse.service.ProductService;
import com.msmepulse.service.PurchaseService;
import com.msmepulse.service.SupplierService;
import com.msmepulse.util.DateUtil;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PurchaseServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient PurchaseService purchaseService = new PurchaseService();
    private final transient SupplierService supplierService = new SupplierService();
    private final transient ProductService productService = new ProductService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        String pathInfo = req.getPathInfo();
        req.setAttribute("activeNav", "purchases");

        if (pathInfo == null || "/".equals(pathInfo)) {
            LocalDate[] range = DateUtil.resolveDateRange(req.getParameter("from"), req.getParameter("to"), 60);
            String status = ValidationUtil.trimToEmpty(req.getParameter("status"));
            if (status.isEmpty()) status = "ALL";
            Long supplierId = ValidationUtil.parseLong(req.getParameter("supplierId"));
            String search = ValidationUtil.trimToEmpty(req.getParameter("search"));

            List<Purchase> purchases = purchaseService.listPurchases(businessId, range[0], range[1], status, supplierId, search);
            req.setAttribute("purchases", purchases);
            req.setAttribute("suppliers", supplierService.listSuppliers(businessId, null, "ALL"));
            req.setAttribute("fromDate", range[0].toString());
            req.setAttribute("toDate", range[1].toString());
            req.setAttribute("status", status);
            req.setAttribute("supplierId", supplierId);
            req.setAttribute("search", search);
            forward(req, resp, "purchases/list.jsp");
        } else if ("/new".equals(pathInfo)) {
            req.setAttribute("suppliers", supplierService.listActiveSuppliers(businessId));
            req.setAttribute("products", productService.listActiveProducts(businessId));
            forward(req, resp, "purchases/form.jsp");
        } else if ("/detail".equals(pathInfo)) {
            Long id = ValidationUtil.parseLong(req.getParameter("id"));
            if (id == null) {
                sendNotFound(req, resp, "Purchase order not found.");
                return;
            }
            try {
                req.setAttribute("purchase", purchaseService.getPurchase(businessId, id));
                forward(req, resp, "purchases/detail.jsp");
            } catch (ResourceNotFoundException e) {
                sendNotFound(req, resp, "Purchase order not found.");
            }
        } else {
            sendNotFound(req, resp, "Purchases page not found.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        long userId = getUserId(req);
        String pathInfo = req.getPathInfo();

        if ("/create".equals(pathInfo)) {
            handleCreate(req, resp, businessId, userId);
        } else if ("/receive".equals(pathInfo)) {
            handleReceive(req, resp, businessId, userId);
        } else if ("/cancel".equals(pathInfo)) {
            handleCancel(req, resp, businessId);
        } else {
            sendNotFound(req, resp, "Invalid purchase action.");
        }
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp, long businessId, long userId)
            throws ServletException, IOException {
        Long supplierId = ValidationUtil.parseLong(req.getParameter("supplierId"));
        String[] productIds = req.getParameterValues("productId");
        String[] quantities = req.getParameterValues("quantity");
        String[] unitCosts = req.getParameterValues("unitCost");

        List<PurchaseService.PurchaseLineRequest> lines = new ArrayList<>();
        if (productIds != null && quantities != null && unitCosts != null
                && productIds.length == quantities.length && productIds.length == unitCosts.length) {
            for (int i = 0; i < productIds.length; i++) {
                if (ValidationUtil.isBlank(productIds[i]) && ValidationUtil.isBlank(quantities[i]) && ValidationUtil.isBlank(unitCosts[i])) {
                    continue;
                }
                Long pid = ValidationUtil.parseLong(productIds[i]);
                Integer qty = ValidationUtil.parseInt(quantities[i]);
                BigDecimal cost = ValidationUtil.parseMoney(unitCosts[i]);
                if (pid == null || qty == null || cost == null) {
                    req.setAttribute("activeNav", "purchases");
                    req.setAttribute("suppliers", supplierService.listActiveSuppliers(businessId));
                    req.setAttribute("products", productService.listActiveProducts(businessId));
                    req.setAttribute("errorMessage", "Each purchase line requires a valid product, positive quantity, and valid unit cost.");
                    forward(req, resp, "purchases/form.jsp");
                    return;
                }
                lines.add(new PurchaseService.PurchaseLineRequest(pid, qty, cost));
            }
        }

        if (supplierId == null) {
            req.setAttribute("activeNav", "purchases");
            req.setAttribute("suppliers", supplierService.listActiveSuppliers(businessId));
            req.setAttribute("products", productService.listActiveProducts(businessId));
            req.setAttribute("errorMessage", "Please select a supplier.");
            forward(req, resp, "purchases/form.jsp");
            return;
        }

        try {
            Purchase created = purchaseService.createDraftPurchase(businessId, userId, supplierId, lines);
            setFlashSuccess(req, "Draft purchase " + created.getPurchaseNumber() + " created. Click \"Receive Goods\" when items arrive to update inventory.");
            redirect(req, resp, "/purchases/detail?id=" + created.getId());
        } catch (ValidationException | ResourceNotFoundException e) {
            req.setAttribute("activeNav", "purchases");
            req.setAttribute("suppliers", supplierService.listActiveSuppliers(businessId));
            req.setAttribute("products", productService.listActiveProducts(businessId));
            req.setAttribute("errorMessage", e.getMessage());
            forward(req, resp, "purchases/form.jsp");
        }
    }

    private void handleReceive(HttpServletRequest req, HttpServletResponse resp, long businessId, long userId)
            throws IOException {
        Long id = ValidationUtil.parseLong(req.getParameter("id"));
        if (id == null) {
            setFlashError(req, "Invalid purchase ID.");
            redirect(req, resp, "/purchases");
            return;
        }
        try {
            Purchase received = purchaseService.receivePurchase(businessId, userId, id);
            setFlashSuccess(req, "Purchase " + received.getPurchaseNumber() + " marked RECEIVED. Inventory stock has been increased.");
            redirect(req, resp, "/purchases/detail?id=" + id);
        } catch (InvalidStateTransitionException | ResourceNotFoundException | ValidationException e) {
            setFlashError(req, e.getMessage());
            redirect(req, resp, "/purchases");
        }
    }

    private void handleCancel(HttpServletRequest req, HttpServletResponse resp, long businessId)
            throws IOException {
        Long id = ValidationUtil.parseLong(req.getParameter("id"));
        if (id == null) {
            setFlashError(req, "Invalid purchase ID.");
            redirect(req, resp, "/purchases");
            return;
        }
        try {
            purchaseService.cancelPurchase(businessId, id);
            setFlashSuccess(req, "Draft purchase order cancelled. Inventory was not modified.");
        } catch (InvalidStateTransitionException | ResourceNotFoundException e) {
            setFlashError(req, e.getMessage());
        }
        redirect(req, resp, "/purchases");
    }
}
