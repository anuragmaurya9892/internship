<%-- divide.jsp --%>
<%@ page errorPage="error.jsp" %>
<% int x = 10 / Integer.parseInt(request.getParameter("n")); %>
<p>10 / <%= request.getParameter("n") %> = <%= x %></p>
