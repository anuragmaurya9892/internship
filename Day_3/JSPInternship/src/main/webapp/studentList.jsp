<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<body>
    <h2>Student List (JSTL c:forEach)</h2>
    <c:forEach var="student" items="${requestScope.students}">
        <p><c:out value="${student.name}" /></p>
    </c:forEach>
</body>
</html>
