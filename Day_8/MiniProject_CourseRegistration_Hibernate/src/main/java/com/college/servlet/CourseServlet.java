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
 * Controller Servlet displaying courses using Hibernate HQL, Criteria API pagination
 * (when {@code page}/{@code pageSize} are provided), and Stream API filtering/sorting.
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
        Integer page = ValidationUtil.parsePositiveInt(req.getParameter("page"));
        Integer pageSize = ValidationUtil.parsePositiveInt(req.getParameter("pageSize"));

        try {
            List<Course> allCourses = courseDAO.findAll();
            List<Course> openCourses = courseDAO.findAvailableCourses(); // HQL: availableSeats > 0
            List<String> durations = courseService.extractDistinctDurations(allCourses);

            List<Course> filteredCourses;
            if (page != null && pageSize != null) {
                // Optional Enhancement: Criteria API pagination
                filteredCourses = courseDAO.findCoursesPaginatedCriteria(
                        search, duration, availableOnly, sortBy, page, pageSize);
                long totalMatching = courseDAO.countCoursesCriteria(search, duration, availableOnly);
                int totalPages = (int) Math.max(1, Math.ceil((double) totalMatching / pageSize));
                req.setAttribute("currentPage", page);
                req.setAttribute("pageSize", pageSize);
                req.setAttribute("totalPages", totalPages);
            } else {
                List<Course> baseCourses = availableOnly ? openCourses : allCourses;
                filteredCourses = courseService.filterAndSortCourses(
                        baseCourses, search, duration, availableOnly, sortBy);
            }

            Set<Integer> registeredCourseIds = registrationDAO.findRegisteredCourseIds(loggedUser.getId());

            req.setAttribute("courses", filteredCourses);
            req.setAttribute("totalCatalogCount", allCourses.size());
            req.setAttribute("openCourseCount", (long) openCourses.size());
            req.setAttribute("durations", durations);
            req.setAttribute("registeredCourseIds", registeredCourseIds);
            req.setAttribute("search", search);
            req.setAttribute("selectedDuration", duration);
            req.setAttribute("availableOnly", availableOnly);
            req.setAttribute("sortBy", sortBy);

            req.getRequestDispatcher("/courses.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            log("Failed to load course catalog via Hibernate", e);
            req.setAttribute("errorMessage", "Unable to load courses from the database. Please try again shortly.");
            req.getRequestDispatcher("/error.jsp").forward(req, resp);
        }
    }
}
