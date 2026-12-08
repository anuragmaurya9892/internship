package com.msmepulse.servlet;

import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.service.SalesService;
import com.msmepulse.util.JsonUtil;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Advisory AJAX stock-check endpoint: GET /api/stock-check?productId={id}&qty={n}
 * Strictly tenant-scoped to session businessId. Authoritative validation happens
 * inside SalesService.createSale under SELECT ... FOR UPDATE.
 */
public class StockCheckApiServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient SalesService salesService = new SalesService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        long businessId = getBusinessId(req);

        Long productId = ValidationUtil.parseLong(req.getParameter("productId"));
        Integer qty = ValidationUtil.parseInt(req.getParameter("qty"));
        if (productId == null || qty == null || qty <= 0) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Valid productId and positive qty are required\"}");
            return;
        }

        try {
            SalesService.StockCheckResult res = salesService.checkStockAdvisory(businessId, productId, qty);
            String json = "{"
                    + "\"productId\":" + res.productId() + ","
                    + "\"productName\":" + JsonUtil.quote(res.productName()) + ","
                    + "\"sku\":" + JsonUtil.quote(res.sku()) + ","
                    + "\"availableStock\":" + res.availableStock() + ","
                    + "\"requestedQuantity\":" + res.requestedQuantity() + ","
                    + "\"sufficient\":" + res.sufficient() + ","
                    + "\"active\":" + res.active() + ","
                    + "\"unitPrice\":" + JsonUtil.quote(res.unitPrice().toPlainString())
                    + "}";
            resp.getWriter().write(json);
        } catch (ResourceNotFoundException e) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            resp.getWriter().write("{\"error\":\"Product not found\"}");
        }
    }
}
