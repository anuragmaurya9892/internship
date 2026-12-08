<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Error — MSME Pulse</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css">
</head>
<body class="auth-page">
<div class="auth-card">
    <div class="auth-header">
        <span class="brand-mark" aria-hidden="true">!</span>
        <h1><c:out value="${empty errorTitle ? 'Something Went Wrong' : errorTitle}"/></h1>
        <p>
            <c:choose>
                <c:when test="${not empty errorMessage}">
                    <c:out value="${errorMessage}"/>
                </c:when>
                <c:when test="${requestScope['jakarta.servlet.error.status_code'] == 404}">
                    The page or record you requested could not be found.
                </c:when>
                <c:otherwise>
                    An unexpected error occurred while processing your request. Please try again.
                </c:otherwise>
            </c:choose>
        </p>
    </div>
    <div style="text-align: center;">
        <c:choose>
            <c:when test="${not empty sessionScope.userId and sessionScope.role eq 'ADMIN'}">
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/admin/businesses">Back to Admin Portal</a>
            </c:when>
            <c:when test="${not empty sessionScope.userId}">
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/dashboard">Return to Dashboard</a>
            </c:when>
            <c:otherwise>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/login">Go to Sign In</a>
            </c:otherwise>
        </c:choose>
    </div>
</div>
</body>
</html>
