<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<body>
<h2>Student Result</h2>

<p>Name: <c:out value="${requestScope.name}" /></p>
<p>Total Marks: <c:out value="${requestScope.total}" /></p>
<p>Percentage: <c:out value="${requestScope.percentage}" />%</p>
<p>Result: <c:out value="${requestScope.result}" /></p>
</body>
</html>
