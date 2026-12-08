package com.msmepulse.servlet;

import com.msmepulse.exception.DuplicateRecordException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Product;
import com.msmepulse.service.ProductService;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class ProductServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private static final int PAGE_SIZE = 15;
    private final transient ProductService productService = new ProductService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        String pathInfo = req.getPathInfo();
        req.setAttribute("activeNav", "inventory");

        if (pathInfo == null || "/".equals(pathInfo)) {
            handleList(req, resp, businessId);
        } else if ("/new".equals(pathInfo)) {
            req.setAttribute("categories", productService.listCategories(businessId));
            req.setAttribute("isEdit", false);
            forward(req, resp, "inventory/form.jsp");
        } else if ("/edit".equals(pathInfo)) {
            Long id = ValidationUtil.parseLong(req.getParameter("id"));
            if (id == null) {
                sendNotFound(req, resp, "Product not found.");
                return;
            }
            try {
                Product product = productService.getProduct(businessId, id);
                req.setAttribute("product", product);
                req.setAttribute("categories", productService.listCategories(businessId));
                req.setAttribute("isEdit", true);
                forward(req, resp, "inventory/form.jsp");
            } catch (ResourceNotFoundException e) {
                sendNotFound(req, resp, "Product not found.");
            }
        } else if ("/movements".equals(pathInfo)) {
            Long productId = ValidationUtil.parseLong(req.getParameter("productId"));
            try {
                if (productId != null) {
                    req.setAttribute("selectedProduct", productService.getProduct(businessId, productId));
                }
                req.setAttribute("movements", productService.listMovements(businessId, productId));
                req.setAttribute("products", productService.listProducts(businessId, null, null, "ALL", false, "name", "ASC", 1, 200));
                forward(req, resp, "inventory/movements.jsp");
            } catch (ResourceNotFoundException e) {
                sendNotFound(req, resp, "Product not found.");
            }
        } else {
            sendNotFound(req, resp, "Inventory page not found.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        long userId = getUserId(req);
        String servletPath = req.getServletPath();
        String pathInfo = req.getPathInfo();

        if ("/categories".equals(servletPath) && "/create".equals(pathInfo)) {
            handleCreateCategory(req, resp, businessId);
            return;
        }

        if ("/create".equals(pathInfo)) {
            handleCreate(req, resp, businessId, userId);
        } else if ("/update".equals(pathInfo)) {
            handleUpdate(req, resp, businessId);
        } else if ("/deactivate".equals(pathInfo)) {
            handleToggleActive(req, resp, businessId, false);
        } else if ("/activate".equals(pathInfo)) {
            handleToggleActive(req, resp, businessId, true);
        } else {
            sendNotFound(req, resp, "Invalid inventory action.");
        }
    }

    private void handleList(HttpServletRequest req, HttpServletResponse resp, long businessId)
            throws ServletException, IOException {
        String search = ValidationUtil.trimToEmpty(req.getParameter("search"));
        Long categoryId = ValidationUtil.parseLong(req.getParameter("categoryId"));
        String status = ValidationUtil.trimToEmpty(req.getParameter("status"));
        if (status.isEmpty()) status = "ACTIVE";
        boolean lowStock = "true".equalsIgnoreCase(req.getParameter("lowStock"))
                || "1".equals(req.getParameter("lowStock"));
        String sortBy = ValidationUtil.trimToEmpty(req.getParameter("sortBy"));
        if (sortBy.isEmpty()) sortBy = "name";
        String sortDir = "DESC".equalsIgnoreCase(req.getParameter("sortDir")) ? "DESC" : "ASC";
        Integer parsedPage = ValidationUtil.parseInt(req.getParameter("page"));
        int page = parsedPage != null && parsedPage > 0 ? parsedPage : 1;

        int totalItems = productService.countProducts(businessId, search, categoryId, status, lowStock);
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / PAGE_SIZE));
        if (page > totalPages) page = totalPages;

        List<Product> products = productService.listProducts(
                businessId, search, categoryId, status, lowStock, sortBy, sortDir, page, PAGE_SIZE
        );

        req.setAttribute("products", products);
        req.setAttribute("categories", productService.listCategories(businessId));
        req.setAttribute("search", search);
        req.setAttribute("categoryId", categoryId);
        req.setAttribute("status", status);
        req.setAttribute("lowStock", lowStock);
        req.setAttribute("sortBy", sortBy);
        req.setAttribute("sortDir", sortDir);
        req.setAttribute("page", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("totalItems", totalItems);
        forward(req, resp, "inventory/list.jsp");
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp, long businessId, long userId)
            throws ServletException, IOException {
        Product product = bindProductForm(req, true);
        try {
            productService.createProduct(businessId, userId, product);
            setFlashSuccess(req, "Product \"" + product.getName() + "\" added successfully.");
            redirect(req, resp, "/products");
        } catch (ValidationException e) {
            req.setAttribute("activeNav", "inventory");
            req.setAttribute("product", product);
            req.setAttribute("categories", productService.listCategories(businessId));
            req.setAttribute("isEdit", false);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", e.getFieldErrors());
            forward(req, resp, "inventory/form.jsp");
        } catch (DuplicateRecordException e) {
            req.setAttribute("activeNav", "inventory");
            req.setAttribute("product", product);
            req.setAttribute("categories", productService.listCategories(businessId));
            req.setAttribute("isEdit", false);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", Map.of(e.getField(), e.getMessage()));
            forward(req, resp, "inventory/form.jsp");
        }
    }

    private void handleUpdate(HttpServletRequest req, HttpServletResponse resp, long businessId)
            throws ServletException, IOException {
        Long id = ValidationUtil.parseLong(req.getParameter("id"));
        if (id == null) {
            sendNotFound(req, resp, "Product not found.");
            return;
        }
        Product product = bindProductForm(req, false);
        product.setId(id);
        try {
            productService.updateProduct(businessId, product);
            setFlashSuccess(req, "Product \"" + product.getName() + "\" updated successfully.");
            redirect(req, resp, "/products");
        } catch (ResourceNotFoundException e) {
            sendNotFound(req, resp, "Product not found.");
        } catch (ValidationException e) {
            req.setAttribute("activeNav", "inventory");
            req.setAttribute("product", product);
            req.setAttribute("categories", productService.listCategories(businessId));
            req.setAttribute("isEdit", true);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", e.getFieldErrors());
            forward(req, resp, "inventory/form.jsp");
        } catch (DuplicateRecordException e) {
            req.setAttribute("activeNav", "inventory");
            req.setAttribute("product", product);
            req.setAttribute("categories", productService.listCategories(businessId));
            req.setAttribute("isEdit", true);
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", Map.of(e.getField(), e.getMessage()));
            forward(req, resp, "inventory/form.jsp");
        }
    }

    private void handleToggleActive(HttpServletRequest req, HttpServletResponse resp, long businessId, boolean active)
            throws IOException {
        Long id = ValidationUtil.parseLong(req.getParameter("id"));
        if (id == null) {
            setFlashError(req, "Invalid product ID.");
            redirect(req, resp, "/products");
            return;
        }
        try {
            productService.setActive(businessId, id, active);
            setFlashSuccess(req, active ? "Product reactivated." : "Product deactivated. Historical transactions remain preserved.");
        } catch (ResourceNotFoundException e) {
            setFlashError(req, "Product not found.");
        }
        redirect(req, resp, "/products");
    }

    private void handleCreateCategory(HttpServletRequest req, HttpServletResponse resp, long businessId)
            throws IOException {
        String name = req.getParameter("name");
        try {
            productService.createCategory(businessId, name);
            setFlashSuccess(req, "Category \"" + ValidationUtil.trimToEmpty(name) + "\" created.");
        } catch (ValidationException | DuplicateRecordException e) {
            setFlashError(req, e.getMessage());
        }
        redirect(req, resp, "/products");
    }

    private Product bindProductForm(HttpServletRequest req, boolean includeInitialStock) {
        Product p = new Product();
        p.setName(req.getParameter("name"));
        p.setSku(req.getParameter("sku"));
        p.setCategoryId(ValidationUtil.parseLong(req.getParameter("categoryId")));
        p.setDescription(req.getParameter("description"));
        p.setPurchasePrice(ValidationUtil.parseMoney(req.getParameter("purchasePrice")));
        p.setSellingPrice(ValidationUtil.parseMoney(req.getParameter("sellingPrice")));
        Integer minStock = ValidationUtil.parseInt(req.getParameter("minimumStock"));
        p.setMinimumStock(minStock != null ? minStock : -1);
        if (includeInitialStock) {
            Integer stock = ValidationUtil.parseInt(req.getParameter("stockQuantity"));
            p.setStockQuantity(stock != null ? stock : -1);
        }
        return p;
    }
}
