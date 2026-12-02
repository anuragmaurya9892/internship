package com.demo.controller;

import com.demo.StudentDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Supplies the students list for the JSTL / EL demonstration page (Section 6). */
@WebServlet("/jstl")
public class JstlDemoServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("students", StudentDao.findAll());
        req.getRequestDispatcher("/WEB-INF/views/jstl.jsp").forward(req, resp);
    }
}
