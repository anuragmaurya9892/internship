<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<body>
    <h2>Welcome Page</h2>
    <p>Welcome, <c:out value="${param.username}" />!</p>
</body>
</html>
