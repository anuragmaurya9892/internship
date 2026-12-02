package com.tcet.servlets;

import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.ServletRequestEvent;
import jakarta.servlet.ServletRequestListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

@WebListener
public class AppListener implements ServletContextListener, HttpSessionListener,
        ServletRequestListener {

    private static final AtomicInteger activeSessions = new AtomicInteger();

    @Override
    public void contextInitialized(ServletContextEvent e) {
        e.getServletContext().setAttribute("startedAt", new Date());
        e.getServletContext().setAttribute("activeSessions", 0);
        System.out.println("[Listener] Application STARTED");
    }

    @Override
    public void contextDestroyed(ServletContextEvent e) {
        System.out.println("[Listener] Application STOPPED");
    }

    @Override
    public void sessionCreated(HttpSessionEvent e) {
        int n = activeSessions.incrementAndGet();
        e.getSession().getServletContext().setAttribute("activeSessions", n);
        System.out.println("[Listener] Session created: " + e.getSession().getId()
                + " active=" + n);
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent e) {
        int n = activeSessions.decrementAndGet();
        e.getSession().getServletContext().setAttribute("activeSessions", n);
        System.out.println("[Listener] Session destroyed: " + e.getSession().getId()
                + " active=" + n);
    }

    @Override
    public void requestInitialized(ServletRequestEvent e) {
        HttpServletRequest req = (HttpServletRequest) e.getServletRequest();
        System.out.println("[Listener] Request started: " + req.getRequestURI());
    }

    @Override
    public void requestDestroyed(ServletRequestEvent e) {
        System.out.println("[Listener] Request finished");
    }
}
