<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sign In — MSME Pulse</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css">
</head>
<body class="auth-page">
<div class="auth-card">
    <div class="auth-header">
        <span class="brand-mark" aria-hidden="true" style="margin: 0 auto;">MP</span>
        <h1>Sign in to MSME Pulse</h1>
        <p>Small Business Operations Intelligence</p>
    </div>

    <c:if test="${not empty flashSuccess}">
        <div class="alert alert-success" role="status"><c:out value="${flashSuccess}"/></div>
    </c:if>
    <c:if test="${not empty successMessage}">
        <div class="alert alert-success" role="status"><c:out value="${successMessage}"/></div>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>

    <form method="post" action="${pageContext.request.contextPath}/login" novalidate>
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

        <div class="field">
            <label for="email">Email Address</label>
            <span id="email-hint" class="hint">Format: owner@business.in</span>
            <input type="email" id="email" name="email" required autocomplete="email"
                   value="<c:out value='${email}'/>"
                   aria-describedby="email-hint" data-error="email-error">
            <div id="email-error" class="error-msg">Enter a valid registered email address.</div>
        </div>

        <div class="field">
            <div style="display: flex; justify-content: space-between; align-items: baseline;">
                <label for="password">Password</label>
                <a href="${pageContext.request.contextPath}/forgot-password" style="font-size: 0.82rem; font-weight: 600;">Forgot password?</a>
            </div>
            <input type="password" id="password" name="password" required autocomplete="current-password"
                   data-error="password-error">
            <div id="password-error" class="error-msg">Please enter your password.</div>
        </div>

        <button type="submit" class="btn btn-primary" style="inline-size: 100%; padding: 0.65rem;">
            Sign In
        </button>
    </form>

    <p style="text-align: center; margin-block-start: 1rem; font-size: 0.88rem;">
        New business? <a href="${pageContext.request.contextPath}/register"><strong>Register your business account</strong></a>
    </p>

    <div class="demo-box">
        <strong>Demo Accounts (Sample Data):</strong><br>
        Owner 1: <code>owner@sharmatraders.in</code> / <code>Owner@123</code><br>
        Owner 2: <code>owner@vermaelectronics.in</code> / <code>Owner@123</code><br>
        Admin: <code>anuragmaurya9892@gmail.com</code> / <code>Admin@123</code>
    </div>
</div>
<script src="${pageContext.request.contextPath}/assets/js/jquery-3.7.1.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
