<%@ page contentType="text/html; charset=UTF-8" import="java.util.*" %>
<%!
    // declaration: a method usable anywhere in this page
    String greet(String name) { return "Hello, " + name + "!"; }
%>
<html><body>
<%
    // scriptlet: Java code
    int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    String part = (hour < 12) ? "Morning" : "Afternoon/Evening";
%>
<h3>Good <%= part %></h3>
<p><%= greet("Asha") %></p>
<%-- Loop mixing Java and HTML --%>
<ul>
<% for (int i = 1; i <= 5; i++) { %>
    <li>Item <%= i %></li>
<% } %>
</ul>
</body></html>
