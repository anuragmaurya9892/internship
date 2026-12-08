package com.msmepulse.servlet;

import com.msmepulse.model.Insight;
import com.msmepulse.service.InsightService;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public class InsightServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient InsightService insightService = new InsightService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        Integer parsedDays = ValidationUtil.parseInt(req.getParameter("days"));
        int lookbackDays = parsedDays != null && parsedDays >= 7 && parsedDays <= 180 ? parsedDays : 30;
        String severityFilter = ValidationUtil.trimToEmpty(req.getParameter("severity"));

        List<Insight> allInsights = insightService.generateInsights(businessId, lookbackDays);
        List<Insight> filtered = (severityFilter.isEmpty() || "ALL".equalsIgnoreCase(severityFilter))
                ? allInsights
                : allInsights.stream().filter(i -> severityFilter.equalsIgnoreCase(i.getSeverity())).toList();

        long criticalCount = allInsights.stream().filter(i -> Insight.CRITICAL.equals(i.getSeverity())).count();
        long warningCount = allInsights.stream().filter(i -> Insight.WARNING.equals(i.getSeverity())).count();
        long infoCount = allInsights.stream().filter(i -> Insight.INFO.equals(i.getSeverity())).count();

        req.setAttribute("activeNav", "insights");
        req.setAttribute("insights", filtered);
        req.setAttribute("lookbackDays", lookbackDays);
        req.setAttribute("severity", severityFilter.isEmpty() ? "ALL" : severityFilter.toUpperCase());
        req.setAttribute("criticalCount", criticalCount);
        req.setAttribute("warningCount", warningCount);
        req.setAttribute("infoCount", infoCount);
        forward(req, resp, "insights.jsp");
    }
}
