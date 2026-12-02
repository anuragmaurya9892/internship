<html>
<body>
<h2>JSP Implicit Objects</h2>
<%
    String name = request.getParameter("name");
    session.setAttribute("studentName", name);
    application.setAttribute("college", "TCET");

    out.println("Student Name: " + name);
    out.println("<br>College: " +
            application.getAttribute("college"));
%>
</body>
</html>
