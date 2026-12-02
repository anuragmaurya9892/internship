<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sr" uri="http://school.example.com/tags" %>
<%!
    public void jspInit() {
        System.out.println("list.jsp initialized");
    }
%>
<%@ include file="header.jsp" %>

<form action="students" method="get">
    <input type="text" name="q" value="<c:out value='${param.q}'/>" placeholder="Search by name">
    <input type="submit" value="Search">
    <a href="students?action=new">+ Add Student</a>
</form>

<jsp:include page="stats.jsp" />

<table border="1" cellpadding="6">
    <tr><th>#</th><th>Name</th><th>Course</th><th>Marks</th><th>Grade</th><th>Actions</th></tr>
    <c:forEach var="s" items="${students}" varStatus="st">
        <tr>
            <td>${st.count}</td>
            <td><c:out value="${s.name}" /></td>
            <td>${s.course}</td>
            <td>${s.marks}</td>
            <td><sr:grade marks="${s.marks}" /></td>
            <td>
                <a href="students?action=edit&id=${s.id}">Edit</a>
                <form action="students" method="post" style="display:inline">
                    <input type="hidden" name="action" value="delete">
                    <input type="hidden" name="id" value="${s.id}">
                    <input type="submit" value="Delete" onclick="return confirm('Delete this student?')">
                </form>
            </td>
        </tr>
    </c:forEach>
</table>
<c:if test="${empty students}"><p>No students found.</p></c:if>

<%@ include file="footer.jsp" %>
