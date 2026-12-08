package com.msmepulse.servlet;

import com.msmepulse.exception.InsufficientStockException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Sale;
import com.msmepulse.service.ProductService;
import com.msmepulse.service.SalesService;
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

public class SaleServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient SalesService salesService = new SalesService();
    private final transient ProductService productService = new ProductService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        String pathInfo = req.getPathInfo();
        req.setAttribute("activeNav", "sales");

        if (pathInfo == null || "/".equals(pathInfo)) {
            LocalDate[] range = DateUtil.resolveDateRange(req.getParameter("from"), req.getParameter("to"), 30);
            String search = ValidationUtil.trimToEmpty(req.getParameter("search"));
            List<Sale> sales = salesService.listSales(businessId, range[0], range[1], search);
            BigDecimal totalRevenue = sales.stream()
                    .filter(s -> "COMPLETED".equalsIgnoreCase(s.getStatus()))
                    .map(Sale::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            req.setAttribute("sales", sales);
            req.setAttribute("totalRevenue", totalRevenue);
            req.setAttribute("fromDate", range[0].toString());
            req.setAttribute("toDate", range[1].toString());
            req.setAttribute("search", search);
            forward(req, resp, "sales/list.jsp");
        } else if ("/new".equals(pathInfo)) {
            req.setAttribute("products", productService.listActiveProducts(businessId));
            forward(req, resp, "sales/form.jsp");
        } else if ("/detail".equals(pathInfo)) {
            Long id = ValidationUtil.parseLong(req.getParameter("id"));
            if (id == null) {
                sendNotFound(req, resp, "Sale record not found.");
                return;
            }
            try {
                req.setAttribute("sale", salesService.getSale(businessId, id));
                forward(req, resp, "sales/detail.jsp");
            } catch (ResourceNotFoundException e) {
                sendNotFound(req, resp, "Sale record not found.");
            }
        } else {
            sendNotFound(req, resp, "Sales page not found.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        long userId = getUserId(req);
        String pathInfo = req.getPathInfo();

        if (!"/create".equals(pathInfo)) {
            sendNotFound(req, resp, "Invalid sales action.");
            return;
        }

        String[] productIds = req.getParameterValues("productId");
        String[] quantities = req.getParameterValues("quantity");

        List<SalesService.SaleLineRequest> lines = new ArrayList<>();
        if (productIds != null && quantities != null && productIds.length == quantities.length) {
            for (int i = 0; i < productIds.length; i++) {
                if (ValidationUtil.isBlank(productIds[i]) && ValidationUtil.isBlank(quantities[i])) {
                    continue;
                }
                Long pid = ValidationUtil.parseLong(productIds[i]);
                Integer qty = ValidationUtil.parseInt(quantities[i]);
                if (pid == null || qty == null) {
                    req.setAttribute("activeNav", "sales");
                    req.setAttribute("products", productService.listActiveProducts(businessId));
                    req.setAttribute("errorMessage", "Each sale line must specify a valid product and positive whole-number quantity.");
                    forward(req, resp, "sales/form.jsp");
                    return;
                }
                lines.add(new SalesService.SaleLineRequest(pid, qty));
            }
        }

        try {
            Sale created = salesService.createSale(businessId, userId, lines);
            setFlashSuccess(req, "Sale " + created.getSaleNumber() + " recorded for \u20B9" + created.getTotalAmount() + ". Stock updated.");
            redirect(req, resp, "/sales/detail?id=" + created.getId());
        } catch (ValidationException | InsufficientStockException | ResourceNotFoundException e) {
            req.setAttribute("activeNav", "sales");
            req.setAttribute("products", productService.listActiveProducts(businessId));
            req.setAttribute("errorMessage", e.getMessage());
            forward(req, resp, "sales/form.jsp");
        }
    }
}
