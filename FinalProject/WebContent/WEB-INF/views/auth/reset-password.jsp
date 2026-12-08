<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Reset Password — MSME Pulse</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css">
</head>
<body class="auth-page">
<div class="auth-card">
    <div class="auth-header">
        <span class="brand-mark" aria-hidden="true" style="margin: 0 auto;">MP</span>
        <h1>Choose a New Password</h1>
        <c:if test="${not empty resetEmail}">
            <p>Resetting password for <strong><c:out value="${resetEmail}"/></strong></p>
        </c:if>
    </div>

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>

    <c:choose>
        <c:when test="${tokenValid}">
            <form id="reset-password-form" method="post" action="${pageContext.request.contextPath}/reset-password" novalidate>
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="token" value="<c:out value='${token}'/>">

                <div class="field">
                    <label for="password">New Password</label>
                    <span id="password-hint" class="hint">At least 8 characters with both letters and numbers.</span>
                    <input type="password" id="password" name="password" required minlength="8"
                           autocomplete="new-password" aria-describedby="password-hint" data-error="password-error">
                    <div id="password-error" class="error-msg <c:if test='${not empty fieldErrors.password}'>visible</c:if>">
                        <c:out value="${empty fieldErrors.password ? 'Password must be at least 8 characters with letters and numbers.' : fieldErrors.password}"/>
                    </div>
                </div>

                <div class="field">
                    <label for="confirmPassword">Confirm New Password</label>
                    <input type="password" id="confirmPassword" name="confirmPassword" required minlength="8"
                           autocomplete="new-password" data-error="confirmPassword-error">
                    <div id="confirmPassword-error" class="error-msg <c:if test='${not empty fieldErrors.confirmPassword}'>visible</c:if>">
                        <c:out value="${empty fieldErrors.confirmPassword ? 'Passwords must match.' : fieldErrors.confirmPassword}"/>
                    </div>
                </div>

                <button type="submit" class="btn btn-primary" style="inline-size: 100%; padding: 0.65rem;">
                    Reset Password
                </button>
            </form>
        </c:when>
        <c:otherwise>
            <div class="alert alert-warning" role="alert">
                This password reset link is invalid, already used, or has expired (links expire after 15 minutes).
            </div>
            <a href="${pageContext.request.contextPath}/forgot-password" class="btn btn-primary" style="inline-size: 100%; padding: 0.65rem;">
                Request a New Reset Link
            </a>
        </c:otherwise>
    </c:choose>

    <p style="text-align: center; margin-block-start: 1rem; font-size: 0.88rem;">
        <a href="${pageContext.request.contextPath}/login"><strong>Back to Sign In</strong></a>
    </p>
</div>
<script src="${pageContext.request.contextPath}/assets/js/jquery-3.7.1.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
