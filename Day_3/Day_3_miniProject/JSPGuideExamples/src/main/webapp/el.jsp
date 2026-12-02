<%@ page contentType="text/html; charset=UTF-8" import="java.util.*" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Attributes a servlet would normally supply --%>
<jsp:useBean id="student" class="com.demo.Student" scope="request" />
<jsp:setProperty name="student" property="name" value="Asha" />
<jsp:setProperty name="student" property="marks" value="82" />
<%
    session.setAttribute("user", "Asha");
    request.setAttribute("marksList", List.of(70, 80, 90));
    Map<String, Integer> scores = new LinkedHashMap<>();
    scores.put("maths", 91);
    request.setAttribute("scoreMap", scores);
%>
<html><body>
<h3>EL basics</h3>
<p>${1 + 2}</p>
<p>param.name: ${param.name}</p>
<p>user (searched in all scopes): ${user}</p>
<p>student.name: ${student.name}</p>
<p>marksList[0]: ${marksList[0]}</p>
<p>scoreMap.maths: ${scoreMap.maths}</p>
<p>sessionScope.user: ${sessionScope.user}</p>

<h3>EL implicit objects</h3>
<p>User-Agent header: ${header["User-Agent"]}</p>
<p>initParam.storeName: ${initParam.storeName}</p>
<p>Context path: ${pageContext.request.contextPath}</p>

<h3>Student: ${student.name}</h3>
<p>Marks: ${student.marks} (${student.marks >= 40 ? "Pass" : "Fail"})</p>
<p>Logged in as: ${sessionScope.user}</p>
<p>City entered: ${param.city}</p>
<a href="${pageContext.request.contextPath}/students">Back to list</a>
<c:if test="${empty missing}"> <p>No student found</p> </c:if>
</body></html>
