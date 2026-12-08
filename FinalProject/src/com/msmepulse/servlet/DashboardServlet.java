package com.msmepulse.servlet;

import com.msmepulse.model.DashboardSummary;
import com.msmepulse.service.DashboardService;
import com.msmepulse.util.DateUtil;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;

public class DashboardServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient DashboardService dashboardService = new DashboardService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);

        String preset = ValidationUtil.trimToEmpty(req.getParameter("preset"));
        LocalDate today = DateUtil.today();
        LocalDate from;
        LocalDate to;

        if ("7d".equals(preset)) {
            to = today;
            from = today.minusDays(6);
        } else if ("90d".equals(preset)) {
            to = today;
            from = today.minusDays(89);
        } else if ("month".equals(preset)) {
            to = today;
            from = today.withDayOfMonth(1);
        } else {
            LocalDate[] range = DateUtil.resolveDateRange(req.getParameter("from"), req.getParameter("to"), 30);
            from = range[0];
            to = range[1];
            if (preset.isEmpty() && req.getParameter("from") == null && req.getParameter("to") == null) {
                preset = "30d";
            }
        }

        DashboardSummary summary = dashboardService.buildDashboard(businessId, from, to);

        req.setAttribute("activeNav", "dashboard");
        req.setAttribute("summary", summary);
        req.setAttribute("fromDate", from.toString());
        req.setAttribute("toDate", to.toString());
        req.setAttribute("preset", preset);
        forward(req, resp, "dashboard.jsp");
    }
}
