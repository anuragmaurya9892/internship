package com.msmepulse.servlet;

import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Business;
import com.msmepulse.model.Message;
import com.msmepulse.service.AdminService;
import com.msmepulse.service.SmtpMailService;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public class AdminServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String search = ValidationUtil.trimToEmpty(req.getParameter("search"));
        String status = ValidationUtil.trimToEmpty(req.getParameter("status"));
        if (status.isEmpty()) status = "ALL";

        List<Business> businesses = adminService.listBusinesses(search, status);
        long activeCount = businesses.stream().filter(b -> "ACTIVE".equalsIgnoreCase(b.getStatus())).count();
        long suspendedCount = businesses.stream().filter(b -> !"ACTIVE".equalsIgnoreCase(b.getStatus())).count();

        req.setAttribute("activeNav", "admin");
        req.setAttribute("businesses", businesses);
        req.setAttribute("activeCount", activeCount);
        req.setAttribute("suspendedCount", suspendedCount);
        req.setAttribute("search", search);
        req.setAttribute("status", status);
        forward(req, resp, "admin/businesses.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        if ("/businesses/status".equals(pathInfo)) {
            Long businessId = ValidationUtil.parseLong(req.getParameter("businessId"));
            String newStatus = req.getParameter("status");
            if (businessId == null) {
                setFlashError(req, "Invalid business ID.");
                redirect(req, resp, "/admin/businesses");
                return;
            }
            try {
                SmtpMailService.DeliveryResult mailResult =
                        adminService.updateBusinessStatus(getUserId(req), businessId, newStatus);
                String statusUpper = newStatus == null ? "" : newStatus.trim().toUpperCase();
                if (mailResult != null && mailResult.isSent()) {
                    setFlashSuccess(req, "Business account status updated to " + statusUpper
                            + " and notification email sent to owner.");
                } else if (mailResult != null && Message.STATUS_DISABLED.equals(mailResult.getStatus())) {
                    setFlashSuccess(req, "Business account status updated to " + statusUpper
                            + " (logged in Messages; SMTP email delivery is disabled).");
                } else {
                    setFlashSuccess(req, "Business account status updated to " + statusUpper
                            + " (logged in Messages; email delivery failed — retry from Admin Messages).");
                }
            } catch (ValidationException | ResourceNotFoundException e) {
                setFlashError(req, e.getMessage());
            }
            redirect(req, resp, "/admin/businesses");
            return;
        }
        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
    }
}
