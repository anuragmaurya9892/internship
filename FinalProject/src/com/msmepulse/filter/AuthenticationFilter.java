package com.msmepulse.filter;

import com.msmepulse.util.CsrfUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public class AuthenticationFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");

        // Security headers
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "SAMEORIGIN");
        resp.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        String path = getRelativePath(req);

        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }

        boolean isPublic = "/".equals(path)
                || "/index.jsp".equals(path)
                || "/login".equals(path)
                || "/register".equals(path)
                || "/forgot-password".equals(path)
                || "/reset-password".equals(path);

        if (isPublic) {
            if ("GET".equalsIgnoreCase(req.getMethod())
                    && ("/login".equals(path) || "/register".equals(path)
                        || "/forgot-password".equals(path) || "/reset-password".equals(path))) {
                CsrfUtil.ensureToken(req.getSession(true));
            }
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        boolean authenticated = session != null
                && session.getAttribute("userId") != null
                && session.getAttribute("businessId") != null
                && session.getAttribute("role") != null;

        if (!authenticated) {
            if (path.startsWith("/api/")) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"error\":\"Authentication required\"}");
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        // Prevent browser caching of authenticated operational screens
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        resp.setHeader("Pragma", "no-cache");

        CsrfUtil.ensureToken(session);
        chain.doFilter(request, response);
    }

    static String getRelativePath(HttpServletRequest req) {
        String uri = req.getRequestURI();
        String ctx = req.getContextPath();
        String path = uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
        return path.isEmpty() ? "/" : path;
    }
}
