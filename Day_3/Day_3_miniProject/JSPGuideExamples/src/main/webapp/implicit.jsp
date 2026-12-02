<%@ page contentType="text/html; charset=UTF-8" %>
<%
    String name = request.getParameter("name");        // request
    if (name != null) session.setAttribute("user", name);   // session
    Integer visits = (Integer) application.getAttribute("visits");   // application
    visits = (visits == null) ? 1 : visits + 1;
    application.setAttribute("visits", visits);
    out.println("<p>Session id: " + session.getId() + "</p>");
    out.println("<p>Browser: " + request.getHeader("User-Agent") + "</p>");
%>
<p>Total visits: <%= application.getAttribute("visits") %></p>
