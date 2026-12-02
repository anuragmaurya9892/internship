<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="header.jsp" %>

<h2>${student.id == 0 ? 'Add Student' : 'Edit Student'}</h2>
<form action="students" method="post">
    <input type="hidden" name="id" value="${student.id}">
    Name: <input type="text" name="name" value="<c:out value='${student.name}'/>"> <span style="color:red">${errors.name}</span><br><br>
    Email: <input type="text" name="email" value="<c:out value='${student.email}'/>"> <span style="color:red">${errors.email}</span><br><br>
    Course:
    <select name="course">
        <option value="">-- choose --</option>
        <c:forEach var="c" items="${courses}">
            <option value="${c}" ${student.course == c ? 'selected' : ''}>${c}</option>
        </c:forEach>
    </select> <span style="color:red">${errors.course}</span><br><br>
    Marks: <input type="text" name="marks" value="${student.marks}"> <span style="color:red">${errors.marks}</span><br><br>
    <input type="submit" value="Save"> <a href="students">Cancel</a>
</form>

<%@ include file="footer.jsp" %>
