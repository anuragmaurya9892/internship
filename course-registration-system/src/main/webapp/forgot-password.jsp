<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Forgot Password" />
<c:set var="activeNav" value="login" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="auth-wrapper">
    <div class="card">
        <h1 class="page-title" style="font-size: 1.45rem;">Forgot Your Password?</h1>
        <p class="page-subtitle" style="margin-bottom: 1.25rem;">
            Enter your registered college email address and we&rsquo;ll email you a single-use reset link valid for 15 minutes.
        </p>

        <c:if test="${not empty requestScope.error}">
            <div class="alert alert-danger" role="alert">
                <span><c:out value="${requestScope.error}" /></span>
            </div>
        </c:if>

        <c:if test="${not empty sessionScope.devResetLink}">
            <div class="dev-mail-box" role="status">
                <strong>Local Dev Preview (SMTP credentials not set yet)</strong>
                <p style="margin: 0.35rem 0 0.65rem;">
                    Simulated reset email for <code><c:out value="${sessionScope.devResetEmail}" /></code>.
                    Configure <code>mail.properties</code> (or <code>MAIL_*</code> env vars) to send via real SMTP.
                </p>
                <a class="btn btn-primary btn-sm" href="${fn:escapeXml(sessionScope.devResetLink)}">
                    Open Password Reset Link
                </a>
            </div>
            <c:remove var="devResetLink" scope="session" />
            <c:remove var="devResetEmail" scope="session" />
        </c:if>

        <form id="forgot-password-form" action="${pageContext.request.contextPath}/forgot-password" method="post" novalidate>
            <div class="field">
                <label for="forgot-email">Registered Email Address</label>
                <span id="forgot-email-hint" class="hint">Format: name@college.edu</span>
                <input
                    class="input-control"
                    type="email"
                    id="forgot-email"
                    name="email"
                    value="${fn:escapeXml(requestScope.formEmail)}"
                    autocomplete="email"
                    spellcheck="false"
                    enterkeyhint="send"
                    aria-describedby="forgot-email-hint"
                    data-error="forgot-email-error"
                    required>
                <div id="forgot-email-error" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Enter a valid email address.
                </div>
            </div>

            <button type="submit" class="btn btn-primary" style="width: 100%; margin-top: 0.35rem;">
                Send Password Reset Link
            </button>
        </form>

        <p style="margin: 1.15rem 0 0; font-size: 0.9rem; color: var(--text-muted); text-align: center;">
            Remembered your password?
            <a href="${pageContext.request.contextPath}/login"><strong>Back to Sign In</strong></a>
        </p>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
