<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Forgot Password — MSME Pulse</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css">
</head>
<body class="auth-page">
<div class="auth-card">
    <div class="auth-header">
        <span class="brand-mark" aria-hidden="true" style="margin: 0 auto;">MP</span>
        <h1>Forgot your password?</h1>
        <p>Enter your registered email address and we'll send you a secure reset link.</p>
    </div>

    <c:if test="${not empty successMessage}">
        <div class="alert alert-success" role="status"><c:out value="${successMessage}"/></div>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>

    <form method="post" action="${pageContext.request.contextPath}/forgot-password" novalidate>
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

        <div class="field">
            <label for="email">Registered Email Address</label>
            <span id="email-hint" class="hint">We'll email a single-use reset link valid for 15 minutes.</span>
            <input type="email" id="email" name="email" required autocomplete="email"
                   value="<c:out value='${email}'/>"
                   aria-describedby="email-hint" data-error="email-error">
            <div id="email-error" class="error-msg <c:if test='${not empty fieldErrors.email}'>visible</c:if>">
                <c:out value="${empty fieldErrors.email ? 'Enter a valid registered email address.' : fieldErrors.email}"/>
            </div>
        </div>

        <button type="submit" class="btn btn-primary" style="inline-size: 100%; padding: 0.65rem;">
            Send Reset Link
        </button>
    </form>

    <p style="text-align: center; margin-block-start: 1rem; font-size: 0.88rem;">
        Remembered your password? <a href="${pageContext.request.contextPath}/login"><strong>Back to Sign In</strong></a>
    </p>
</div>
<script src="${pageContext.request.contextPath}/assets/js/jquery-3.7.1.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
