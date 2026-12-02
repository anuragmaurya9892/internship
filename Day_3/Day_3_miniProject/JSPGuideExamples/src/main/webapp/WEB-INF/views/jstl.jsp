<%@ page contentType="text/html; charset=UTF-8" import="java.util.*,com.demo.Student" %>
<%@ taglib prefix="c"  uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:useBean id="now" class="java.util.Date" />
<c:set var="price" value="1250.5" />
<html><body>
<%-- Loop over a list sent by a servlet (request attribute "students") --%>
<table border="1">
  <tr><th>#</th><th>Name</th><th>Marks</th><th>Result</th></tr>
  <c:forEach var="s" items="${students}" varStatus="st">
    <tr>
      <td>${st.count}</td>
      <td><c:out value="${s.name}" /></td>
      <td>${s.marks}</td>
      <td>
        <c:choose>
          <c:when test="${s.marks >= 75}">Distinction</c:when>
          <c:when test="${s.marks >= 40}">Pass</c:when>
          <c:otherwise>Fail</c:otherwise>
        </c:choose>
      </td>
    </tr>
  </c:forEach>
</table>
<c:if test="${empty students}"><p>No students found.</p></c:if>

<%-- Number loop --%>
<p><c:forEach var="i" begin="1" end="5">${i} </c:forEach></p>

<h3>Formatting and function tags</h3>
<p><fmt:formatNumber value="${price}" type="currency" currencySymbol="Rs. " /></p>
<p><fmt:formatNumber value="${0.256}" type="percent" /></p>
<p><fmt:formatDate value="${now}" pattern="dd-MM-yyyy" /></p>
<p>Count: ${fn:length(students)}</p>
<c:forEach var="s" items="${students}">
  <p>${fn:toUpperCase(s.name)} | contains "Asha": ${fn:contains(s.name, "Asha")} | substring: ${fn:substring(s.name, 0, 3)}</p>
</c:forEach>

<h3>Old style (scriptlet) versus modern style (EL + JSTL)</h3>
<%-- Old style --%>
<% for (Student s : (List<Student>) request.getAttribute("students")) { %>
    <p><%= s.getName() %></p>
<% } %>
<%-- Modern style --%>
<c:forEach var="s" items="${students}"><p>${s.name}</p></c:forEach>
</body></html>
