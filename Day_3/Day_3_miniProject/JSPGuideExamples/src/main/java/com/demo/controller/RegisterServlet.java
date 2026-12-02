package com.demo.controller;

import com.demo.Student;
import com.demo.StudentDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shows the form on GET, validates on POST (Section 8). */
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private void showForm(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("courses", List.of("Java", "Python", "Web Technology"));
        req.getRequestDispatcher("/WEB-INF/views/form.jsp").forward(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        showForm(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String name  = req.getParameter("name");
        String email = req.getParameter("email");
        String course = req.getParameter("course");
        Map<String, String> errors = new HashMap<>();
        if (name == null || name.isBlank())            errors.put("name", "Name is required");
        if (email == null || !email.contains("@"))     errors.put("email", "Enter a valid email");
        if (course == null || course.isEmpty())        errors.put("course", "Choose a course");
        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);   // back to the form; param.* refills the fields
            showForm(req, resp);
        } else {
            // save the student here (this demo stores the name with 0 marks), then redirect
            StudentDao.add(new Student(name.trim(), 0));
            resp.sendRedirect(req.getContextPath() + "/students");
        }
    }
}
