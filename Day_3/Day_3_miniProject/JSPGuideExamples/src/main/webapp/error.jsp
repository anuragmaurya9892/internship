<%-- error.jsp --%>
<%@ page isErrorPage="true" %>
<h3>Something went wrong</h3>
<p>Message: <%= exception.getMessage() %></p>
