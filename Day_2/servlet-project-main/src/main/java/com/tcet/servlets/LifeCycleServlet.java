package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(urlPatterns = "/lifecycle", loadOnStartup = 1)
public class LifeCycleServlet extends HttpServlet {

    private AtomicInteger requestCount;

    @Override
    public void init() throws ServletException {
        requestCount = new AtomicInteger(0);
        System.out.println("[LifeCycle] init() called - servlet created");
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        System.out.println("[LifeCycle] service() called for " + req.getMethod());
        super.service(req, res);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        int n = requestCount.incrementAndGet();
        System.out.println("[LifeCycle] doGet() called, request number " + n);
        res.setContentType("text/html");
        PrintWriter out = res.getWriter();
        out.println("<h2>Life Cycle Demo</h2>");
        out.println("<p>Requests served so far: " + n + "</p>");
    }

    @Override
    public void destroy() {
        System.out.println("[LifeCycle] destroy() called - servlet removed");
    }
}
