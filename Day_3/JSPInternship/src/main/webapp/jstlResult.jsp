<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<body>
    <h2>JSTL Conditional and Loop Tags</h2>

    <c:out value="Welcome to JSP Internship" />

    <c:set var="marks" value="85" scope="page" />
    <p>Marks: ${marks}</p>

    <c:if test="${marks >= 40}">
        <h3>Result: PASS</h3>
    </c:if>

    <c:set var="gradeMarks" value="75" />
    <p>Grade:
        <c:choose>
            <c:when test="${gradeMarks >= 75}">
                Distinction
            </c:when>
            <c:when test="${gradeMarks >= 40}">
                Pass
            </c:when>
            <c:otherwise>
                Fail
            </c:otherwise>
        </c:choose>
    </p>

    <c:forEach var="i" begin="1" end="5">
        <p>Number: ${i}</p>
    </c:forEach>
</body>
</html>
