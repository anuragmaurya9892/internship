<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Reset Password" />
<c:set var="activeNav" value="login" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="auth-wrapper">
    <div class="card">
        <h1 class="page-title" style="font-size: 1.45rem;">Choose a New Password</h1>

        <c:choose>
            <c:when test="${requestScope.tokenValid}">
                <p class="page-subtitle" style="margin-bottom: 1.25rem;">
                    <c:choose>
                        <c:when test="${not empty requestScope.maskedEmail}">
                            Setting a new password for <strong><c:out value="${requestScope.maskedEmail}" /></strong>.
                        </c:when>
                        <c:otherwise>
                            Enter and confirm your new strong password below.
                        </c:otherwise>
                    </c:choose>
                </p>

                <c:if test="${not empty requestScope.errors}">
                    <div class="alert alert-danger" role="alert">
                        <div>
                            <strong>Please fix the following:</strong>
                            <ul class="error-list">
                                <c:forEach var="err" items="${requestScope.errors}">
                                    <li><c:out value="${err}" /></li>
                                </c:forEach>
                            </ul>
                        </div>
                    </div>
                </c:if>

                <form id="reset-password-form" action="${pageContext.request.contextPath}/reset-password" method="post" novalidate>
                    <input type="hidden" name="token" value="${fn:escapeXml(requestScope.token)}">

                    <div class="field">
                        <label for="reset-password">New Password</label>
                        <ul id="reset-password-rules" class="rules-list">
                            <li id="reset-rule-len">At least 8 characters</li>
                            <li id="reset-rule-upper">One uppercase letter</li>
                            <li id="reset-rule-lower">One lowercase letter</li>
                            <li id="reset-rule-num">One number</li>
                            <li id="reset-rule-special">One special character</li>
                        </ul>
                        <div class="password-row">
                            <input
                                class="input-control"
                                type="password"
                                id="reset-password"
                                name="password"
                                autocomplete="new-password"
                                enterkeyhint="next"
                                minlength="8"
                                pattern="(?=.*\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[\W_]).{8,64}"
                                aria-describedby="reset-password-rules"
                                data-error="reset-password-error"
                                required>
                            <button
                                type="button"
                                class="toggle-password-btn"
                                data-target="reset-password"
                                aria-pressed="false"
                                aria-label="Show password">Show</button>
                        </div>
                        <div id="reset-password-error" class="error-msg">
                            <span role="img" aria-label="Error">&#9888;</span> Password must meet all requirements listed above.
                        </div>
                    </div>

                    <div class="field">
                        <label for="reset-confirm-password">Confirm New Password</label>
                        <div class="password-row">
                            <input
                                class="input-control"
                                type="password"
                                id="reset-confirm-password"
                                name="confirmPassword"
                                autocomplete="new-password"
                                enterkeyhint="done"
                                data-error="reset-confirm-error"
                                required>
                            <button
                                type="button"
                                class="toggle-password-btn"
                                data-target="reset-confirm-password"
                                aria-pressed="false"
                                aria-label="Show confirm password">Show</button>
                        </div>
                        <div id="reset-confirm-error" class="error-msg">
                            <span role="img" aria-label="Error">&#9888;</span> Passwords do not match.
                        </div>
                    </div>

                    <button type="submit" class="btn btn-primary" style="width: 100%; margin-top: 0.35rem;">
                        Update Password
                    </button>
                </form>
            </c:when>
            <c:otherwise>
                <div class="alert alert-danger" role="alert" style="margin-top: 1rem;">
                    <span>
                        <c:out value="${requestScope.error}"
                               default="This password reset link is invalid or has expired." />
                    </span>
                </div>
                <div style="display: flex; gap: 0.65rem; flex-wrap: wrap; margin-top: 1rem;">
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/forgot-password">
                        Request New Reset Link
                    </a>
                    <a class="btn btn-secondary" href="${pageContext.request.contextPath}/login">
                        Back to Sign In
                    </a>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
