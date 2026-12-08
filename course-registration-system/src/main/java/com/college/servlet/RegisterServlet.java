package com.college.servlet;

import com.college.dao.StudentDAO;
import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.PasswordUtil;
import com.college.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles new student account registration with both server-side validation and salted password hashing.
 */
public class RegisterServlet extends HttpServlet {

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
        req.getRequestDispatcher("/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String name = ValidationUtil.trim(req.getParameter("name"));
        String email = ValidationUtil.trim(req.getParameter("email")).toLowerCase();
        String password = req.getParameter("password");
        String mobile = ValidationUtil.normalizeMobile(req.getParameter("mobile"));

        List<String> errors = new ArrayList<>();
        if (!ValidationUtil.isValidName(name)) {
            errors.add("Please enter a valid full name (2–100 letters).");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            errors.add("Please enter a valid email address.");
        }
        if (!ValidationUtil.isValidPassword(password)) {
            errors.add("Password must be 8–64 characters and include uppercase, lowercase, a digit, and a special character.");
        }
        if (!ValidationUtil.isValidMobile(mobile)) {
            errors.add("Please enter a valid 10-digit mobile number starting with 6–9.");
        }

        if (errors.isEmpty()) {
            try {
                if (studentDAO.emailExists(email)) {
                    errors.add("An account with this email address already exists. Try signing in instead.");
                } else {
                    Student student = new Student();
                    student.setName(name);
                    student.setEmail(email);
                    student.setPassword(PasswordUtil.hashPassword(password));
                    student.setMobile(mobile);
                    student.setRole(Student.ROLE_STUDENT);

                    studentDAO.save(student);

                    HttpSession session = req.getSession(true);
                    session.setAttribute("flashSuccess",
                            "Account created successfully! Please sign in with your email and password.");
                    resp.sendRedirect(req.getContextPath() + "/login");
                    return;
                }
            } catch (DataAccessException e) {
                log("Error while registering student", e);
                errors.add("Unable to complete registration due to a database error. Please try again.");
            }
        }

        req.setAttribute("errors", errors);
        req.setAttribute("formName", name);
        req.setAttribute("formEmail", email);
        req.setAttribute("formMobile", mobile);
        req.getRequestDispatcher("/register.jsp").forward(req, resp);
    }
}
