package com.college.servlet;

import com.college.dao.CourseDAO;
import com.college.dao.RegistrationDAO;
import com.college.model.Course;
import com.college.model.Student;
import com.college.service.CourseService;
import com.college.util.DataAccessException;
import com.college.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * Controller Servlet displaying available courses with Stream API filtering and Comparator sorting.
 */
public class CourseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient CourseDAO courseDAO;
    private transient RegistrationDAO registrationDAO;
    private transient CourseService courseService;

    @Override
    public void init() {
        this.courseDAO = new CourseDAO();
        this.registrationDAO = new RegistrationDAO();
        this.courseService = new CourseService();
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

        String search = ValidationUtil.trim(req.getParameter("search"));
        String duration = ValidationUtil.trim(req.getParameter("duration"));
        boolean availableOnly = "true".equalsIgnoreCase(req.getParameter("availableOnly"))
                || "on".equalsIgnoreCase(req.getParameter("availableOnly"));
        String sortBy = ValidationUtil.trim(req.getParameter("sortBy"));
        if (sortBy.isEmpty()) {
            sortBy = "name";
        }

        try {
            List<Course> allCourses = courseDAO.findAll();
            List<String> durations = courseService.extractDistinctDurations(allCourses);
            List<Course> filteredCourses = courseService.filterAndSortCourses(
                    allCourses, search, duration, availableOnly, sortBy);
            Set<Integer> registeredCourseIds = registrationDAO.findRegisteredCourseIds(loggedUser.getId());

            long openCourseCount = allCourses.stream().filter(c -> c.getAvailableSeats() > 0).count();

            req.setAttribute("courses", filteredCourses);
            req.setAttribute("totalCatalogCount", allCourses.size());
            req.setAttribute("openCourseCount", openCourseCount);
            req.setAttribute("durations", durations);
            req.setAttribute("registeredCourseIds", registeredCourseIds);
            req.setAttribute("search", search);
            req.setAttribute("selectedDuration", duration);
            req.setAttribute("availableOnly", availableOnly);
            req.setAttribute("sortBy", sortBy);

            req.getRequestDispatcher("/courses.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            log("Failed to load course catalog", e);
            req.setAttribute("errorMessage", "Unable to load courses from the database. Please try again shortly.");
            req.getRequestDispatcher("/error.jsp").forward(req, resp);
        }
    }
}
