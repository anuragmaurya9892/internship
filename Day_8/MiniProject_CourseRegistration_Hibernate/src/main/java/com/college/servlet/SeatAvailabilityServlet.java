package com.college.servlet;

import com.college.dao.CourseDAO;
import com.college.dao.RegistrationDAO;
import com.college.model.Course;
import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.ValidationUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

/**
 * JSON AJAX endpoint ({@code GET /api/seats?courseId=...}) consumed by jQuery
 * to inspect live seat availability before and during enrollment.
 */
public class SeatAvailabilityServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient CourseDAO courseDAO;
    private transient RegistrationDAO registrationDAO;

    @Override
    public void init() {
        this.courseDAO = new CourseDAO();
        this.registrationDAO = new RegistrationDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        Integer courseId = ValidationUtil.parsePositiveInt(req.getParameter("courseId"));
        if (courseId == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Valid courseId parameter is required.\"}");
            return;
        }

        HttpSession session = req.getSession(false);
        Student loggedUser = (session != null) ? (Student) session.getAttribute("loggedUser") : null;
        if (loggedUser == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Session expired. Please sign in.\"}");
            return;
        }

        try {
            Optional<Course> courseOpt = courseDAO.findById(courseId);
            if (courseOpt.isEmpty()) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write("{\"error\":\"Course not found.\"}");
                return;
            }

            Course course = courseOpt.get();
            boolean alreadyRegistered = !loggedUser.isAdmin()
                    && registrationDAO.isAlreadyRegistered(loggedUser.getId(), courseId);

            String status;
            if (alreadyRegistered) {
                status = "REGISTERED";
            } else if (course.getAvailableSeats() <= 0) {
                status = "FULL";
            } else if (course.getAvailableSeats() <= 3) {
                status = "LIMITED";
            } else {
                status = "AVAILABLE";
            }

            String json = "{"
                    + "\"courseId\":" + course.getId()
                    + ",\"courseName\":\"" + ValidationUtil.escapeJson(course.getName()) + "\""
                    + ",\"totalSeats\":" + course.getTotalSeats()
                    + ",\"availableSeats\":" + course.getAvailableSeats()
                    + ",\"enrolledCount\":" + course.getEnrolledCount()
                    + ",\"alreadyRegistered\":" + alreadyRegistered
                    + ",\"status\":\"" + status + "\""
                    + "}";
            resp.getWriter().write(json);
        } catch (DataAccessException e) {
            log("Failed to fetch seat availability", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Database error while checking seat availability.\"}");
        }
    }
}
