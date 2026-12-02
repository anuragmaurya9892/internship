package com.bookstore.filter;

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

/**
 * Authentication filter protecting /home, /catalog, /cart, and /checkout.
 * Registered in web.xml (no @WebFilter annotation).
 */
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        filterConfig.getServletContext().log("AuthFilter initialized.");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getServletPath();
        // Public paths that must never be blocked
        if ("/login".equals(path) || "/login.html".equals(path)
                || "/index.html".equals(path) || "/notfound.html".equals(path)
                || path.endsWith(".css")) {
            chain.doFilter(request, response);
            return;
        }

        // HttpSession: getSession(false) avoids creating an anonymous session
        HttpSession session = req.getSession(false);
        boolean loggedIn = (session != null && session.getAttribute("user") != null);

        if (!loggedIn) {
            // Redirect anonymous users to login.html (with URL rewriting support)
            resp.sendRedirect(resp.encodeRedirectURL(req.getContextPath() + "/login.html"));
            return;
        }

        // User is authenticated; continue to protected servlet
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // Nothing to clean up
    }
}
