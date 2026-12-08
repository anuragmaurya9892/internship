package com.college.servlet;

import com.college.dao.CourseDAO;
import com.college.model.Course;
import com.college.util.DataAccessException;
import com.college.util.RegistrationException;
import com.college.util.ValidationUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Handles Admin CRUD operations (Add, Update, Delete) on {@code courses}.
 */
public class AdminCourseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient CourseDAO courseDAO;

    @Override
    public void init() {
        this.courseDAO = new CourseDAO();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loggedUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        String action = ValidationUtil.trim(req.getParameter("action"));

        try {
            switch (action.toLowerCase()) {
                case "add" -> handleAdd(req, session);
                case "update" -> handleUpdate(req, session);
                case "delete" -> handleDelete(req, session);
                default -> session.setAttribute("flashError", "Unsupported course action.");
            }
        } catch (RegistrationException e) {
            session.setAttribute("flashError", e.getMessage());
        } catch (DataAccessException e) {
            log("Admin course management DB error", e);
            session.setAttribute("flashError", "Database error while saving course changes.");
        }

        resp.sendRedirect(req.getContextPath() + "/admin/dashboard");
    }

    private void handleAdd(HttpServletRequest req, HttpSession session) {
        String name = ValidationUtil.trim(req.getParameter("name"));
        String instructor = ValidationUtil.trim(req.getParameter("instructor"));
        String duration = ValidationUtil.trim(req.getParameter("duration"));
        Integer totalSeats = ValidationUtil.parsePositiveInt(req.getParameter("totalSeats"));

        String validationError = validateCourseInputs(name, instructor, duration, totalSeats);
        if (validationError != null) {
            session.setAttribute("flashError", validationError);
            return;
        }

        Course course = new Course();
        course.setName(name);
        course.setInstructor(instructor);
        course.setDuration(duration);
        course.setTotalSeats(totalSeats);
        course.setAvailableSeats(totalSeats);

        courseDAO.save(course);
        session.setAttribute("flashSuccess", "Course \"" + name + "\" added successfully.");
    }

    private void handleUpdate(HttpServletRequest req, HttpSession session) throws RegistrationException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        String name = ValidationUtil.trim(req.getParameter("name"));
        String instructor = ValidationUtil.trim(req.getParameter("instructor"));
        String duration = ValidationUtil.trim(req.getParameter("duration"));
        Integer totalSeats = ValidationUtil.parsePositiveInt(req.getParameter("totalSeats"));

        if (id == null) {
            session.setAttribute("flashError", "Invalid course ID for update.");
            return;
        }
        String validationError = validateCourseInputs(name, instructor, duration, totalSeats);
        if (validationError != null) {
            session.setAttribute("flashError", validationError);
            return;
        }

        Course course = new Course();
        course.setId(id);
        course.setName(name);
        course.setInstructor(instructor);
        course.setDuration(duration);
        course.setTotalSeats(totalSeats);

        boolean updated = courseDAO.updateCourseSafely(course);
        if (updated) {
            session.setAttribute("flashSuccess",
                    "Course \"" + name + "\" updated (Available seats: " + course.getAvailableSeats() + ").");
        } else {
            session.setAttribute("flashError", "Course could not be updated.");
        }
    }

    private void handleDelete(HttpServletRequest req, HttpSession session) {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        if (id == null) {
            session.setAttribute("flashError", "Invalid course ID for deletion.");
            return;
        }
        boolean deleted = courseDAO.delete(id);
        if (deleted) {
            session.setAttribute("flashSuccess", "Course deleted successfully.");
        } else {
            session.setAttribute("flashError", "Course was not found or already deleted.");
        }
    }

    private String validateCourseInputs(String name, String instructor, String duration, Integer totalSeats) {
        if (!ValidationUtil.isValidCourseField(name, 150)) {
            return "Course name must be between 2 and 150 characters.";
        }
        if (!ValidationUtil.isValidCourseField(instructor, 100)) {
            return "Instructor name must be between 2 and 100 characters.";
        }
        if (!ValidationUtil.isValidCourseField(duration, 50)) {
            return "Duration must be between 2 and 50 characters (e.g., 6 Weeks).";
        }
        if (totalSeats == null || totalSeats > 500) {
            return "Total seats must be a whole number between 1 and 500.";
        }
        return null;
    }
}
