<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="total" value="0" />
<c:forEach var="s" items="${students}"><c:set var="total" value="${total + s.marks}" /></c:forEach>
<p>Students shown: <b>${fn:length(students)}</b> |
 Average marks: <b><fmt:formatNumber value="${empty students ? 0 : total / fn:length(students)}" maxFractionDigits="1" /></b></p>
