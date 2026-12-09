package com.college.servlet;

import com.college.dao.StudentDAO;
import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

/**
 * Handles session-based login for both Students and Administrators.
 */
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient StudentDAO studentDAO;

    @Override
    public void init() {
        this.studentDAO = new StudentDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("loggedUser") != null) {
            Student user = (Student) session.getAttribute("loggedUser");
            resp.sendRedirect(req.getContextPath() + (user.isAdmin() ? "/admin/dashboard" : "/courses"));
            return;
        }
        req.getRequestDispatcher("/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String email = ValidationUtil.trim(req.getParameter("email")).toLowerCase();
        String password = req.getParameter("password");

        if (!ValidationUtil.isValidEmail(email) || password == null || password.isEmpty()) {
            req.setAttribute("error", "Please enter a valid email address and password.");
            req.setAttribute("formEmail", email);
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
            return;
        }

        try {
            Optional<Student> authenticated = studentDAO.authenticate(email, password);
            if (authenticated.isEmpty()) {
                req.setAttribute("error", "Invalid email or password. Please check your credentials and try again.");
                req.setAttribute("formEmail", email);
                req.getRequestDispatcher("/login.jsp").forward(req, resp);
                return;
            }

            Student user = authenticated.get();

            // Prevent session fixation by creating a fresh session on authentication
            HttpSession existing = req.getSession(false);
            if (existing != null) {
                existing.invalidate();
            }
            HttpSession session = req.getSession(true);
            session.setAttribute("loggedUser", user);
            session.setAttribute("userRole", user.getRole());
            session.setMaxInactiveInterval(30 * 60); // 30 minutes
            session.setAttribute("flashSuccess", "Welcome back, " + user.getName() + "!");

            if (user.isAdmin()) {
                resp.sendRedirect(req.getContextPath() + "/admin/dashboard");
            } else {
                resp.sendRedirect(req.getContextPath() + "/courses");
            }
        } catch (DataAccessException e) {
            log("Database error during login", e);
            req.setAttribute("error", "Could not connect to the database. Please verify MySQL is running and try again.");
            req.setAttribute("formEmail", email);
            req.getRequestDispatcher("/login.jsp").forward(req, resp);
        }
    }
}
