package com.school.controller;

import com.school.dao.StudentDao;
import com.school.model.Student;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;

@WebServlet("/students")
public class StudentServlet extends HttpServlet {
    private static final List<String> COURSES = List.of("Java", "Python", "Web Technology");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = req.getParameter("action");
        if (action == null) action = "list";

        switch (action) {
            case "new" -> {
                req.setAttribute("student", new Student());
                req.setAttribute("courses", COURSES);
                forward(req, resp, "form.jsp");
            }
            case "edit" -> {
                Student s = StudentDao.findById(Integer.parseInt(req.getParameter("id")));
                if (s == null) {
                    resp.sendError(404, "Student not found");
                    return;
                }
                req.setAttribute("student", s);
                req.setAttribute("courses", COURSES);
                forward(req, resp, "form.jsp");
            }
            default -> { // list + search
                synchronized (this) { // visitor counter (application scope)
                    ServletContext app = getServletContext();
                    Integer v = (Integer) app.getAttribute("visits");
                    app.setAttribute("visits", v == null ? 1 : v + 1);
                }
                req.setAttribute("students", StudentDao.search(req.getParameter("q")));
                forward(req, resp, "list.jsp");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        if ("delete".equals(req.getParameter("action"))) {
            StudentDao.delete(Integer.parseInt(req.getParameter("id")));
            resp.sendRedirect(req.getContextPath() + "/students");
            return;
        }

        // rebuild a Student from the submitted form
        Student s = new Student();
        String id = req.getParameter("id");
        s.setId(id == null || id.isEmpty() ? 0 : Integer.parseInt(id));
        s.setName(req.getParameter("name"));
        s.setEmail(req.getParameter("email"));
        s.setCourse(req.getParameter("course"));

        Map<String, String> errors = new HashMap<>();
        if (s.getName() == null || s.getName().isBlank()) errors.put("name", "Name is required");
        if (s.getEmail() == null || !s.getEmail().contains("@")) errors.put("email", "Enter a valid email");
        if (s.getCourse() == null || s.getCourse().isEmpty()) errors.put("course", "Choose a course");
        try {
            int m = Integer.parseInt(req.getParameter("marks"));
            if (m < 0 || m > 100) errors.put("marks", "Marks must be 0 to 100");
            s.setMarks(m);
        } catch (NumberFormatException e) {
            errors.put("marks", "Marks must be a number");
        }

        if (!errors.isEmpty()) { // show the form again with the typed values
            req.setAttribute("errors", errors);
            req.setAttribute("student", s);
            req.setAttribute("courses", COURSES);
            forward(req, resp, "form.jsp");
            return;
        }

        StudentDao.save(s);
        resp.sendRedirect(req.getContextPath() + "/students"); // Post/Redirect/Get
    }

    private void forward(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + view).forward(req, resp);
    }
}
