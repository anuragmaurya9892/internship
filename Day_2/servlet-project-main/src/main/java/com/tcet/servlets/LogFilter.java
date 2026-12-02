package com.tcet.servlets;

import java.io.IOException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;

@WebFilter("/*")
public class LogFilter implements Filter {

    @Override
    public void init(FilterConfig cfg) throws ServletException {
        System.out.println("[LogFilter] init()");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        long start = System.currentTimeMillis();
        System.out.println("[LogFilter] BEFORE " + req.getMethod() + " " + req.getRequestURI());

        chain.doFilter(request, response);

        long ms = System.currentTimeMillis() - start;
        System.out.println("[LogFilter] AFTER " + req.getRequestURI() + " took " + ms + " ms");
    }

    @Override
    public void destroy() {
        System.out.println("[LogFilter] destroy()");
    }
}
