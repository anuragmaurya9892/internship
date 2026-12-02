package com.bookstore.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;

/**
 * Logs HTTP method, request URI, User-Agent header, and execution time for every request.
 * Registered in web.xml with /* pattern (no @WebFilter annotation).
 */
public class LogFilter implements Filter {

    private ServletContext context;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        this.context = filterConfig.getServletContext();
        context.log("LogFilter initialized.");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;

        // Read HTTP request header (User-Agent)
        String userAgent = req.getHeader("User-Agent");
        long startTime = System.currentTimeMillis();

        // Pass request down the filter chain to the target filter/servlet
        chain.doFilter(request, response);

        long durationMs = System.currentTimeMillis() - startTime;
        context.log(String.format("[LogFilter] %s %s | User-Agent: %s | Time: %d ms",
                req.getMethod(), req.getRequestURI(), userAgent, durationMs));
    }

    @Override
    public void destroy() {
        if (context != null) {
            context.log("LogFilter destroyed.");
        }
    }
}
