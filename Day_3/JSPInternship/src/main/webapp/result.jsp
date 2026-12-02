<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<body>
<h2>Registration Details</h2>
<p>Student Name: <c:out value="${param.name}" /></p>
<p>Roll Number: <c:out value="${param.roll}" /></p>
<p>Department: <c:out value="${param.department}" /></p>
</body>
</html>
