<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html><body>
<h2>Student Registration</h2>
<form action="${pageContext.request.contextPath}/register" method="post">
  Name:
  <input type="text" name="name" value="<c:out value='${param.name}'/>">
  <span style="color:red">${errors.name}</span><br><br>
  Email:
  <input type="text" name="email" value="<c:out value='${param.email}'/>">
  <span style="color:red">${errors.email}</span><br><br>
  Gender:
  <input type="radio" name="gender" value="Male"   ${param.gender == 'Male'   ? 'checked' : ''}> Male
  <input type="radio" name="gender" value="Female" ${param.gender == 'Female' ? 'checked' : ''}> Female<br><br>
  Course:
  <select name="course">
    <option value="">-- choose --</option>
    <c:forEach var="c" items="${courses}">             <%-- list sent by the servlet --%>
      <option value="${c}" ${param.course == c ? 'selected' : ''}>${c}</option>
    </c:forEach>
  </select>
  <span style="color:red">${errors.course}</span><br><br>
  <input type="checkbox" name="agree" value="yes"> I agree to the rules<br><br>
  <input type="submit" value="Register">
</form>
</body></html>
