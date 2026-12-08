package com.college.servlet;

import com.college.dao.RegistrationDAO;
import com.college.model.Registration;
import com.college.model.Student;
import com.college.util.DataAccessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

/**
 * Displays the authenticated student's registered courses ("My Courses").
 */
public class MyCoursesServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient RegistrationDAO registrationDAO;

    @Override
    public void init() {
        this.registrationDAO = new RegistrationDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        Student loggedUser = (session != null) ? (Student) session.getAttribute("loggedUser") : null;
        if (loggedUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            List<Registration> myRegistrations = registrationDAO.findByStudentId(loggedUser.getId());
            req.setAttribute("myRegistrations", myRegistrations);
            req.getRequestDispatcher("/mycourses.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            log("Failed to load registered courses for studentId=" + loggedUser.getId(), e);
            req.setAttribute("errorMessage", "Unable to retrieve your registered courses right now.");
            req.getRequestDispatcher("/error.jsp").forward(req, resp);
        }
    }
}
