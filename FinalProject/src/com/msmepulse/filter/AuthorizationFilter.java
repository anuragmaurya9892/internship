package com.msmepulse.filter;

import com.msmepulse.model.Business;
import com.msmepulse.model.User;
import com.msmepulse.service.AuthService;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public class AuthorizationFilter implements Filter {
    private final AuthService authService = new AuthService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = AuthenticationFilter.getRelativePath(req);
        if (path.startsWith("/assets/")
                || "/".equals(path)
                || "/index.jsp".equals(path)
                || "/login".equals(path)
                || "/register".equals(path)
                || "/forgot-password".equals(path)
                || "/reset-password".equals(path)
                || "/logout".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        long userId = (Long) session.getAttribute("userId");
        long businessId = (Long) session.getAttribute("businessId");
        String role = String.valueOf(session.getAttribute("role"));

        // Verify live user and business status
        User user = authService.getActiveUser(userId, businessId);
        Business business = authService.getBusiness(businessId);
        if (user == null || !"ACTIVE".equalsIgnoreCase(user.getStatus())
                || business == null || !"ACTIVE".equalsIgnoreCase(business.getStatus())) {
            session.invalidate();
            if (path.startsWith("/api/")) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"error\":\"Account is inactive or suspended\"}");
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/login?suspended=1");
            return;
        }

        boolean isAdminRoute = path.startsWith("/admin");
        if (isAdminRoute && !"ADMIN".equalsIgnoreCase(role)) {
            denyAccess(req, resp, "Administrator access is required for this page.");
            return;
        }

        if (!isAdminRoute && "ADMIN".equalsIgnoreCase(role)) {
            if ("/dashboard".equals(path)) {
                resp.sendRedirect(req.getContextPath() + "/admin/businesses");
                return;
            }
            denyAccess(req, resp, "System administrators manage registered business accounts and do not perform business transaction entry.");
            return;
        }

        chain.doFilter(request, response);
    }

    private void denyAccess(HttpServletRequest req, HttpServletResponse resp, String message)
            throws ServletException, IOException {
        String path = AuthenticationFilter.getRelativePath(req);
        if (path.startsWith("/api/")) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write("{\"error\":\"Forbidden\"}");
            return;
        }
        resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
        req.setAttribute("errorCode", 403);
        req.setAttribute("errorTitle", "Access Denied");
        req.setAttribute("errorMessage", message);
        req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req, resp);
    }
}
