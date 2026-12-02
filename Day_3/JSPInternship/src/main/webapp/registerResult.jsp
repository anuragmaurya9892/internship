<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<body>
    <h2>Registration Details (From Servlet)</h2>
    <p>Student Name: <c:out value="${requestScope.name}" /></p>
    <p>Roll Number: <c:out value="${requestScope.roll}" /></p>
    <p>Department: <c:out value="${requestScope.department}" /></p>
</body>
</html>
