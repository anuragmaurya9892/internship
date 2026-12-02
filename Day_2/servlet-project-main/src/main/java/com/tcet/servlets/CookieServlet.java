package com.tcet.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLDecoder;
import java.net.URLEncoder;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/cookie")
public class CookieServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        String action = req.getParameter("action");
        res.setContentType("text/html");
        PrintWriter out = res.getWriter();

        if ("set".equals(action)) {
            String name = req.getParameter("name");
            if (name == null || name.isBlank()) name = "Guest";
            Cookie c = new Cookie("username", URLEncoder.encode(name, "UTF-8"));
            c.setMaxAge(60 * 60);
            c.setHttpOnly(true);
            res.addCookie(c);
            out.println("<p>Cookie saved for " + name + ".</p>");
        } else if ("delete".equals(action)) {
            Cookie c = new Cookie("username", "");
            c.setMaxAge(0);
            res.addCookie(c);
            out.println("<p>Cookie deleted.</p>");
        } else {
            String user = null;
            Cookie[] cookies = req.getCookies();
            if (cookies != null) {
                for (Cookie k : cookies) {
                    if ("username".equals(k.getName())) {
                        user = URLDecoder.decode(k.getValue(), "UTF-8");
                    }
                }
            }
            out.println(user == null ? "<p>No cookie found.</p>"
                    : "<p>Welcome back, " + user + "!</p>");
        }

        out.println("<p><a href='cookie?action=set&name=Khushi'>set</a> | "
                + "<a href='cookie?action=read'>read</a> | "
                + "<a href='cookie?action=delete'>delete</a></p>");
    }
}
