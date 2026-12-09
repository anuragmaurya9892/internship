package com.college.filter;

import com.college.model.Student;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Security and encoding Filter protecting Student and Admin routes using {@link HttpSession}.
 * Configured in {@code WEB-INF/web.xml}.
 */
public class AuthenticationFilter implements Filter {

    private static final Set<String> PROTECTED_EXACT_PATHS = Set.of(
            "/courses",
            "/courses.jsp",
            "/mycourses",
            "/mycourses.jsp",
            "/enroll"
    );

    @Override
    public void init(FilterConfig filterConfig) {
        // Filter lifecycle hook
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");

        String contextPath = req.getContextPath();
        String uri = req.getRequestURI();
        String path = uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;

        boolean isProtected = PROTECTED_EXACT_PATHS.contains(path)
                || path.startsWith("/api/")
                || path.startsWith("/admin");

        // Prevent caching and referrer leakage on password reset pages containing one-time tokens
        if ("/reset-password".equals(path) || "/forgot-password".equals(path)) {
            resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            resp.setHeader("Pragma", "no-cache");
            resp.setDateHeader("Expires", 0);
            resp.setHeader("Referrer-Policy", "no-referrer");
        }

        // Allow public pages, static assets, and unknown routes (so Tomcat serves 404 error.jsp)
        if (!isProtected) {
            chain.doFilter(request, response);
            return;
        }

        // Prevent caching of protected pages so browser Back button does not expose stale sessions
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        HttpSession session = req.getSession(false);
        Student loggedUser = (session != null) ? (Student) session.getAttribute("loggedUser") : null;

        if (loggedUser == null) {
            if (isAjaxRequest(req) || path.startsWith("/api/")) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"error\":\"Session expired. Please sign in again.\"}");
                return;
            }
            HttpSession freshSession = req.getSession(true);
            freshSession.setAttribute("flashError", "Please sign in to access that page.");
            resp.sendRedirect(contextPath + "/login");
            return;
        }

        // Role-based access control for Admin routes
        if (path.startsWith("/admin")) {
            if (!loggedUser.isAdmin()) {
                if (isAjaxRequest(req)) {
                    resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    resp.setContentType("application/json;charset=UTF-8");
                    resp.getWriter().write("{\"error\":\"Administrator privileges required.\"}");
                    return;
                }
                session.setAttribute("flashError", "Access denied: Administrator privileges are required.");
                resp.sendRedirect(contextPath + "/courses");
                return;
            }
            // Route direct JSP visits through the MVC controller Servlet
            if ("/admin/dashboard.jsp".equals(path)) {
                resp.sendRedirect(contextPath + "/admin/dashboard");
                return;
            }
        }

        // Ensure protected JSP views are always loaded via their MVC Servlets
        if ("/courses.jsp".equals(path)) {
            resp.sendRedirect(contextPath + "/courses");
            return;
        }
        if ("/mycourses.jsp".equals(path)) {
            resp.sendRedirect(contextPath + "/mycourses");
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // Filter lifecycle cleanup
    }

    private boolean isAjaxRequest(HttpServletRequest req) {
        return "XMLHttpRequest".equalsIgnoreCase(req.getHeader("X-Requested-With"));
    }
}
