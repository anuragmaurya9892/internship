package com.msmepulse.filter;

import com.msmepulse.util.CsrfUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public class CsrfFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if ("POST".equalsIgnoreCase(req.getMethod())) {
            HttpSession session = req.getSession(false);
            String token = req.getParameter(CsrfUtil.FORM_PARAM);
            if (token == null || token.isEmpty()) {
                token = req.getHeader(CsrfUtil.HEADER_NAME);
            }
            if (!CsrfUtil.isValid(session, token)) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                req.setAttribute("errorCode", 403);
                req.setAttribute("errorTitle", "Invalid or Expired Security Token");
                req.setAttribute("errorMessage",
                        "Your form submission could not be verified (CSRF protection). Please go back, refresh the page, and submit again.");
                req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req, resp);
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
