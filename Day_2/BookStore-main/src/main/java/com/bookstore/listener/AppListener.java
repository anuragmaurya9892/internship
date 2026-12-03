package com.bookstore.listener;

import com.bookstore.model.Book;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Application lifecycle and session lifecycle listener.
 * Registered via @WebListener annotation (NOT duplicated in web.xml).
 */
@WebListener
public class AppListener implements ServletContextListener, HttpSessionListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // ServletContext: shared application-scope storage across all servlets
        ServletContext ctx = sce.getServletContext();

        // Populate book catalogue into application scope (preserving insertion order)
        Map<Integer, Book> books = new LinkedHashMap<>();
        books.put(1, new Book(1, "Head First Java", "Kathy Sierra", 650.0));
        books.put(2, new Book(2, "Effective Java", "Joshua Bloch", 720.0));
        books.put(3, new Book(3, "Clean Code", "Robert Martin", 590.0));

        // Application-scope attributes: catalogue, activeUsers, visitCount
        ctx.setAttribute("catalogue", Collections.unmodifiableMap(books));
        // Thread-safe counters using AtomicInteger
        ctx.setAttribute("activeUsers", new AtomicInteger(0));
        ctx.setAttribute("visitCount", new AtomicInteger(0));

        // ServletContext.log(): writes startup message to container logs
        ctx.log("BookStore AppListener initialized: 3 books loaded and counters created.");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        sce.getServletContext().log("BookStore AppListener destroyed.");
    }

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        ServletContext ctx = se.getSession().getServletContext();
        AtomicInteger activeUsers = (AtomicInteger) ctx.getAttribute("activeUsers");
        if (activeUsers != null) {
            int count = activeUsers.incrementAndGet();
            ctx.log("Session created (" + se.getSession().getId() + "). Active users: " + count);
        }
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        ServletContext ctx = se.getSession().getServletContext();
        AtomicInteger activeUsers = (AtomicInteger) ctx.getAttribute("activeUsers");
        if (activeUsers != null) {
            // Clamp at 0 so counter never goes negative
            int count = activeUsers.updateAndGet(v -> v > 0 ? v - 1 : 0);
            ctx.log("Session destroyed (" + se.getSession().getId() + "). Active users: " + count);
        }
    }
}
