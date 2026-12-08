package com.msmepulse.servlet;

import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Supplier;
import com.msmepulse.service.ProductService;
import com.msmepulse.service.SupplierService;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class SupplierServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient SupplierService supplierService = new SupplierService();
    private final transient ProductService productService = new ProductService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        String pathInfo = req.getPathInfo();
        req.setAttribute("activeNav", "suppliers");

        if (pathInfo == null || "/".equals(pathInfo)) {
            String search = ValidationUtil.trimToEmpty(req.getParameter("search"));
            String status = ValidationUtil.trimToEmpty(req.getParameter("status"));
            if (status.isEmpty()) status = "ALL";
            Long editId = ValidationUtil.parseLong(req.getParameter("editId"));
            if (editId != null) {
                try {
                    req.setAttribute("editSupplier", supplierService.getSupplier(businessId, editId));
                } catch (ResourceNotFoundException e) {
                    setFlashError(req, "Supplier not found.");
                }
            }
            req.setAttribute("suppliers", supplierService.listSuppliers(businessId, search, status));
            req.setAttribute("search", search);
            req.setAttribute("status", status);
            forward(req, resp, "suppliers/list.jsp");
        } else if ("/prices".equals(pathInfo)) {
            Long productId = ValidationUtil.parseLong(req.getParameter("productId"));
            req.setAttribute("comparisons", supplierService.comparePrices(businessId, productId));
            req.setAttribute("products", productService.listProducts(businessId, null, null, "ALL", false, "name", "ASC", 1, 200));
            req.setAttribute("selectedProductId", productId);
            forward(req, resp, "suppliers/comparison.jsp");
        } else {
            sendNotFound(req, resp, "Supplier page not found.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        String pathInfo = req.getPathInfo();

        if ("/create".equals(pathInfo)) {
            Supplier s = bindSupplier(req);
            try {
                supplierService.createSupplier(businessId, s);
                setFlashSuccess(req, "Supplier \"" + s.getName() + "\" added successfully.");
            } catch (ValidationException e) {
                setFlashError(req, e.getMessage());
            }
            redirect(req, resp, "/suppliers");
        } else if ("/update".equals(pathInfo)) {
            Long id = ValidationUtil.parseLong(req.getParameter("id"));
            if (id == null) {
                setFlashError(req, "Invalid supplier ID.");
                redirect(req, resp, "/suppliers");
                return;
            }
            Supplier s = bindSupplier(req);
            s.setId(id);
            try {
                supplierService.updateSupplier(businessId, s);
                setFlashSuccess(req, "Supplier \"" + s.getName() + "\" updated.");
            } catch (ValidationException | ResourceNotFoundException e) {
                setFlashError(req, e.getMessage());
            }
            redirect(req, resp, "/suppliers");
        } else if ("/deactivate".equals(pathInfo)) {
            toggleSupplier(req, resp, businessId, false);
        } else if ("/activate".equals(pathInfo)) {
            toggleSupplier(req, resp, businessId, true);
        } else {
            sendNotFound(req, resp, "Invalid supplier action.");
        }
    }

    private void toggleSupplier(HttpServletRequest req, HttpServletResponse resp, long businessId, boolean active)
            throws IOException {
        Long id = ValidationUtil.parseLong(req.getParameter("id"));
        if (id == null) {
            setFlashError(req, "Invalid supplier ID.");
            redirect(req, resp, "/suppliers");
            return;
        }
        try {
            supplierService.setActive(businessId, id, active);
            setFlashSuccess(req, active ? "Supplier reactivated." : "Supplier deactivated.");
        } catch (ResourceNotFoundException e) {
            setFlashError(req, "Supplier not found.");
        }
        redirect(req, resp, "/suppliers");
    }

    private Supplier bindSupplier(HttpServletRequest req) {
        Supplier s = new Supplier();
        s.setName(req.getParameter("name"));
        s.setContactPerson(req.getParameter("contactPerson"));
        s.setEmail(req.getParameter("email"));
        s.setPhone(req.getParameter("phone"));
        s.setAddress(req.getParameter("address"));
        return s;
    }
}
