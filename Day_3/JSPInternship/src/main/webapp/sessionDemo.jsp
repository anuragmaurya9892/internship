<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<body>
    <h2>Session Scope Demo (Exercise 4)</h2>
    <p>Open <a href="implicit.jsp?name=Anurag%20Maurya">implicit.jsp?name=Anurag Maurya</a> first.
       It stores the name in the session; it is read here with EL.</p>
    <p>Student name from session: <c:out value="${sessionScope.studentName}" /></p>
    <p>College from application scope: <c:out value="${applicationScope.college}" /></p>
</body>
</html>
