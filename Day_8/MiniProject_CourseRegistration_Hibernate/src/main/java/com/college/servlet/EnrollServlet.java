package com.college.servlet;

import com.college.dao.RegistrationDAO;
import com.college.dao.RegistrationDAO.EnrollmentResult;
import com.college.model.Student;
import com.college.notification.NotificationClient;
import com.college.util.DataAccessException;
import com.college.util.RegistrationException;
import com.college.util.ValidationUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Handles atomic transactional Hibernate course enrollment and course dropping,
 * and triggers the TCP {@link com.college.notification.NotificationServer} via {@link NotificationClient}
 * upon every successful registration or drop.
 */
public class EnrollServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient RegistrationDAO registrationDAO;
    private transient NotificationClient notificationClient;

    @Override
    public void init() {
        this.registrationDAO = new RegistrationDAO();
        this.notificationClient = new NotificationClient();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        Student loggedUser = (session != null) ? (Student) session.getAttribute("loggedUser") : null;
        boolean ajax = "XMLHttpRequest".equalsIgnoreCase(req.getHeader("X-Requested-With"));
        if (loggedUser == null) {
            if (ajax) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"success\":false,\"message\":\"Session expired. Please sign in.\"}");
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }

        String action = ValidationUtil.trim(req.getParameter("action"));
        if (action.isEmpty()) {
            action = "register";
        }
        String returnTo = ValidationUtil.trim(req.getParameter("returnTo"));
        if (!"/mycourses".equals(returnTo)) {
            returnTo = "/courses";
        }

        if (loggedUser.isAdmin()) {
            respond(req, resp, session, ajax, false,
                    "Admin accounts manage courses rather than enrolling. Sign in as a Student to register.",
                    null, false, returnTo);
            return;
        }

        Integer courseId = ValidationUtil.parsePositiveInt(req.getParameter("courseId"));
        if (courseId == null) {
            respond(req, resp, session, ajax, false, "Invalid course selection.", null, false, returnTo);
            return;
        }

        try {
            if ("drop".equalsIgnoreCase(action)) {
                registrationDAO.dropCourse(loggedUser.getId(), courseId);
                String ack = notificationClient.notifyCourseDrop(
                        loggedUser.getName(), loggedUser.getEmail(), courseId);
                respond(req, resp, session, ajax, true,
                        "Course dropped successfully and your seat has been released.",
                        null, ack != null, "/mycourses");
            } else {
                EnrollmentResult result = registrationDAO.registerStudentForCourseWithDetails(
                        loggedUser.getId(), courseId);

                // Trigger TCP Notification Server after transactional Hibernate commit
                String ack = notificationClient.notifyCourseRegistration(
                        loggedUser.getName(),
                        loggedUser.getEmail(),
                        result.courseName(),
                        result.remainingSeats());

                respond(req, resp, session, ajax, true,
                        "Course registration successful! Your seat is confirmed.",
                        result.remainingSeats(), ack != null, returnTo);
            }
        } catch (RegistrationException e) {
            respond(req, resp, session, ajax, false, e.getMessage(), null, false, returnTo);
        } catch (DataAccessException e) {
            log("Transactional Hibernate registration error", e);
            respond(req, resp, session, ajax, false,
                    "A database error occurred while processing your request. No changes were committed.",
                    null, false, returnTo);
        }
    }

    private void respond(
            HttpServletRequest req,
            HttpServletResponse resp,
            HttpSession session,
            boolean ajax,
            boolean success,
            String message,
            Integer remainingSeats,
            boolean notificationSent,
            String redirectPath) throws IOException {

        if (ajax) {
            resp.setStatus(success ? HttpServletResponse.SC_OK : HttpServletResponse.SC_CONFLICT);
            resp.setContentType("application/json;charset=UTF-8");
            StringBuilder json = new StringBuilder();
            json.append("{\"success\":").append(success)
                    .append(",\"message\":\"").append(ValidationUtil.escapeJson(message)).append("\"")
                    .append(",\"notificationSent\":").append(notificationSent);
            if (remainingSeats != null) {
                json.append(",\"availableSeats\":").append(remainingSeats);
            }
            json.append("}");
            resp.getWriter().write(json.toString());
            return;
        }

        if (success) {
            session.setAttribute("flashSuccess", message);
        } else {
            session.setAttribute("flashError", message);
        }
        resp.sendRedirect(req.getContextPath() + redirectPath);
    }
}
