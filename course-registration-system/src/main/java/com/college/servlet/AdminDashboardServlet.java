package com.college.servlet;

import com.college.dao.CourseDAO;
import com.college.dao.RegistrationDAO;
import com.college.dao.StudentDAO;
import com.college.model.Course;
import com.college.model.CourseReport;
import com.college.model.Registration;
import com.college.model.Student;
import com.college.service.CourseService;
import com.college.util.DataAccessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Admin Dashboard controller displaying course management, student enrollment roster,
 * and Stream-generated course-wise registration reports.
 */
public class AdminDashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient CourseDAO courseDAO;
    private transient StudentDAO studentDAO;
    private transient RegistrationDAO registrationDAO;
    private transient CourseService courseService;

    @Override
    public void init() {
        this.courseDAO = new CourseDAO();
        this.studentDAO = new StudentDAO();
        this.registrationDAO = new RegistrationDAO();
        this.courseService = new CourseService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        try {
            Map<Integer, Course> courseMap = courseDAO.findAllAsMap();
            List<Course> courses = new ArrayList<>(courseMap.values());
            List<Student> students = studentDAO.findAllStudentsOnly();
            List<Registration> registrations = registrationDAO.findAllWithDetails();

            List<CourseReport> courseReports = courseService.buildCourseWiseReport(courses, registrations);
            Map<Integer, List<Registration>> studentRegistrationsMap =
                    courseService.groupRegistrationsByStudent(students, registrations);

            int totalSeats = courseService.calculateTotalSeats(courses);
            int totalAvailableSeats = courseService.calculateTotalAvailableSeats(courses);
            int totalEnrolledSeats = Math.max(0, totalSeats - totalAvailableSeats);
            int overallOccupancyPercent = totalSeats > 0
                    ? (int) Math.round((totalEnrolledSeats * 100.0) / totalSeats)
                    : 0;

            req.setAttribute("courses", courses);
            req.setAttribute("students", students);
            req.setAttribute("registrations", registrations);
            req.setAttribute("courseReports", courseReports);
            req.setAttribute("studentRegistrationsMap", studentRegistrationsMap);

            req.setAttribute("totalCourses", courses.size());
            req.setAttribute("totalStudents", students.size());
            req.setAttribute("totalRegistrations", registrations.size());
            req.setAttribute("totalSeats", totalSeats);
            req.setAttribute("totalAvailableSeats", totalAvailableSeats);
            req.setAttribute("overallOccupancyPercent", overallOccupancyPercent);

            req.getRequestDispatcher("/admin/dashboard.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            log("Failed to load admin dashboard", e);
            req.setAttribute("errorMessage", "Unable to load administrator dashboard data from MySQL.");
            req.getRequestDispatcher("/error.jsp").forward(req, resp);
        }
    }
}
