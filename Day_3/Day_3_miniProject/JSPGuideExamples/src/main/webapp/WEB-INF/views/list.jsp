<%-- View: WEB-INF/views/list.jsp --%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<h2>Students (${students.size()})</h2>
<c:forEach var="s" items="${students}">
  <p>${s.name} - ${s.marks}</p>
</c:forEach>
<hr>
<form action="students" method="post">
  Name: <input type="text" name="name" required>
  Marks: <input type="number" name="marks" required>
  <input type="submit" value="Add">
</form>
<p><a href="register">Register form</a> | <a href="index.jsp">Home</a></p>
