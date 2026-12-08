package com.college.servlet;

import com.college.dao.RegistrationDAO;
import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.RegistrationException;
import com.college.util.ValidationUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Handles atomic transactional course enrollment and course dropping.
 * Supports both standard form POST (Post/Redirect/Get) and jQuery AJAX JSON requests.
 */
public class EnrollServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private transient RegistrationDAO registrationDAO;

    @Override
    public void init() {
        this.registrationDAO = new RegistrationDAO();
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
                    null, returnTo);
            return;
        }

        Integer courseId = ValidationUtil.parsePositiveInt(req.getParameter("courseId"));
        if (courseId == null) {
            respond(req, resp, session, ajax, false, "Invalid course selection.", null, returnTo);
            return;
        }

        try {
            if ("drop".equalsIgnoreCase(action)) {
                registrationDAO.dropCourse(loggedUser.getId(), courseId);
                respond(req, resp, session, ajax, true,
                        "Course dropped successfully and your seat has been released.",
                        null, "/mycourses");
            } else {
                int remainingSeats = registrationDAO.registerStudentForCourse(loggedUser.getId(), courseId);
                respond(req, resp, session, ajax, true,
                        "Course registration successful! Your seat is confirmed.",
                        remainingSeats, returnTo);
            }
        } catch (RegistrationException e) {
            respond(req, resp, session, ajax, false, e.getMessage(), null, returnTo);
        } catch (DataAccessException e) {
            log("Transactional registration error", e);
            respond(req, resp, session, ajax, false,
                    "A database error occurred while processing your request. No changes were committed.",
                    null, returnTo);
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
            String redirectPath) throws IOException {

        if (ajax) {
            resp.setStatus(success ? HttpServletResponse.SC_OK : HttpServletResponse.SC_CONFLICT);
            resp.setContentType("application/json;charset=UTF-8");
            StringBuilder json = new StringBuilder();
            json.append("{\"success\":").append(success)
                    .append(",\"message\":\"").append(ValidationUtil.escapeJson(message)).append("\"");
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
