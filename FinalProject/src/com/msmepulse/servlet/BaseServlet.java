package com.msmepulse.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public abstract class BaseServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected long getBusinessId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return (Long) session.getAttribute("businessId");
    }

    protected long getUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return (Long) session.getAttribute("userId");
    }

    protected String getUserRole(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return String.valueOf(session.getAttribute("role"));
    }

    protected void setFlashSuccess(HttpServletRequest req, String message) {
        HttpSession session = req.getSession(true);
        session.setAttribute("flashSuccess", message);
    }

    protected void setFlashError(HttpServletRequest req, String message) {
        HttpSession session = req.getSession(true);
        session.setAttribute("flashError", message);
    }

    protected void consumeFlash(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            Object ok = session.getAttribute("flashSuccess");
            if (ok != null) {
                req.setAttribute("flashSuccess", ok);
                session.removeAttribute("flashSuccess");
            }
            Object err = session.getAttribute("flashError");
            if (err != null) {
                req.setAttribute("flashError", err);
                session.removeAttribute("flashError");
            }
        }
    }

    protected void forward(HttpServletRequest req, HttpServletResponse resp, String viewPath)
            throws ServletException, IOException {
        consumeFlash(req);
        req.getRequestDispatcher("/WEB-INF/views/" + viewPath).forward(req, resp);
    }

    protected void sendNotFound(HttpServletRequest req, HttpServletResponse resp, String message)
            throws ServletException, IOException {
        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
        req.setAttribute("errorCode", 404);
        req.setAttribute("errorTitle", "Record Not Found");
        req.setAttribute("errorMessage", message);
        req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req, resp);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String relativePath)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + relativePath);
    }
}
