<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<body>

<%-- 1. Implicit 'request' object is ready to use --%>
<%
    String user = request.getParameter("username");
    String pass = request.getParameter("password");
%>

<%-- 2. Mix logic directly with clean HTML tags --%>
<% if ("admin".equals(user) && "1234".equals(pass)) { %>
    <h2>Welcome, <%= user %>!</h2>
<% } else { %>
    <h2 style="color:red;">Invalid credentials!</h2>
<% } %>

</body>
</html>
