<%@ page isErrorPage="true" contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html><head><title>Error</title></head><body>
<h2>Sorry, something went wrong</h2>
<p>Status: ${pageContext.errorData.statusCode}</p>
<p>Message: <c:out value="${pageContext.exception.message}" /></p>
<a href="${pageContext.request.contextPath}/students">Back to the list</a>
</body></html>
