<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Sign In" />
<c:set var="activeNav" value="login" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="auth-wrapper">
    <div class="card">
        <h1 class="page-title" style="font-size: 1.45rem;">Sign In to Your Account</h1>
        <p class="page-subtitle" style="margin-bottom: 1.25rem;">
            Students and Administrators sign in with their college email address.
        </p>

        <c:if test="${not empty requestScope.error}">
            <div class="alert alert-danger" role="alert">
                <span><c:out value="${requestScope.error}" /></span>
            </div>
        </c:if>

        <form id="login-form" action="${pageContext.request.contextPath}/login" method="post" novalidate>
            <div class="field">
                <label for="login-email">Email Address</label>
                <span id="login-email-hint" class="hint">Format: name@college.edu</span>
                <input
                    class="input-control"
                    type="email"
                    id="login-email"
                    name="email"
                    value="${fn:escapeXml(requestScope.formEmail)}"
                    autocomplete="username"
                    spellcheck="false"
                    enterkeyhint="next"
                    aria-describedby="login-email-hint"
                    data-error="login-email-error"
                    required>
                <div id="login-email-error" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Enter a valid email address.
                </div>
            </div>

            <div class="field">
                <div class="label-row">
                    <label for="login-password">Password</label>
                    <a class="forgot-link" href="${pageContext.request.contextPath}/forgot-password">Forgot password?</a>
                </div>
                <div class="password-row">
                    <input
                        class="input-control"
                        type="password"
                        id="login-password"
                        name="password"
                        autocomplete="current-password"
                        enterkeyhint="done"
                        data-error="login-password-error"
                        required>
                    <button
                        type="button"
                        class="toggle-password-btn"
                        data-target="login-password"
                        aria-pressed="false"
                        aria-label="Show password">Show</button>
                </div>
                <div id="login-password-error" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Please enter your password.
                </div>
            </div>

            <button type="submit" class="btn btn-primary" style="width: 100%; margin-top: 0.35rem;">
                Sign In
            </button>
        </form>

        <p style="margin: 1.15rem 0 0; font-size: 0.9rem; color: var(--text-muted); text-align: center;">
            New student?
            <a href="${pageContext.request.contextPath}/register"><strong>Create a student account</strong></a>
        </p>

        <div class="demo-box">
            <h2>Demo Accounts (from <code>sql/schema.sql</code>)</h2>
            <div><strong>Admin:</strong> <code>admin@college.edu</code> / <code>Admin@123</code></div>
            <div><strong>Student:</strong> <code>aarav@college.edu</code> / <code>Student@123</code></div>
            <div class="demo-creds">
                <button type="button" class="btn btn-secondary btn-sm js-fill-demo"
                        data-email="aarav@college.edu" data-password="Student@123">
                    Fill Student Demo
                </button>
                <button type="button" class="btn btn-secondary btn-sm js-fill-demo"
                        data-email="admin@college.edu" data-password="Admin@123">
                    Fill Admin Demo
                </button>
            </div>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
