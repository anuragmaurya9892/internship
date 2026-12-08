<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Student Registration" />
<c:set var="activeNav" value="register" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="auth-wrapper">
    <div class="card">
        <h1 class="page-title" style="font-size: 1.45rem;">Create Student Account</h1>
        <p class="page-subtitle" style="margin-bottom: 1.25rem;">
            Register to browse college courses and reserve seats online.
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

        <form id="register-form" action="${pageContext.request.contextPath}/register" method="post" novalidate>
            <div class="field">
                <label for="reg-name">Full Name</label>
                <span id="reg-name-hint" class="hint">Enter your full name as shown on your college ID</span>
                <input
                    class="input-control"
                    type="text"
                    id="reg-name"
                    name="name"
                    value="${fn:escapeXml(requestScope.formName)}"
                    autocomplete="name"
                    enterkeyhint="next"
                    minlength="2"
                    maxlength="100"
                    aria-describedby="reg-name-hint"
                    data-error="reg-name-error"
                    required>
                <div id="reg-name-error" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Enter your full name (2–100 letters).
                </div>
            </div>

            <div class="field">
                <label for="reg-email">Email Address</label>
                <span id="reg-email-hint" class="hint">Format: you@college.edu</span>
                <input
                    class="input-control"
                    type="email"
                    id="reg-email"
                    name="email"
                    value="${fn:escapeXml(requestScope.formEmail)}"
                    autocomplete="username"
                    spellcheck="false"
                    enterkeyhint="next"
                    aria-describedby="reg-email-hint"
                    data-error="reg-email-error"
                    required>
                <div id="reg-email-error" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Enter a valid email address (e.g., you@college.edu).
                </div>
            </div>

            <div class="field">
                <label for="reg-mobile">Mobile Number</label>
                <span id="reg-mobile-hint" class="hint">10-digit mobile number (e.g., 9876543210)</span>
                <input
                    class="input-control"
                    type="tel"
                    id="reg-mobile"
                    name="mobile"
                    value="${fn:escapeXml(requestScope.formMobile)}"
                    autocomplete="tel"
                    inputmode="numeric"
                    enterkeyhint="next"
                    pattern="[6-9][0-9]{9}"
                    aria-describedby="reg-mobile-hint"
                    data-error="reg-mobile-error"
                    required>
                <div id="reg-mobile-error" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Enter a valid 10-digit mobile number starting with 6–9.
                </div>
            </div>

            <div class="field">
                <label for="reg-password">Password</label>
                <ul id="reg-password-rules" class="rules-list">
                    <li id="rule-len">At least 8 characters</li>
                    <li id="rule-upper">One uppercase letter</li>
                    <li id="rule-lower">One lowercase letter</li>
                    <li id="rule-num">One number</li>
                    <li id="rule-special">One special character</li>
                </ul>
                <div class="password-row">
                    <input
                        class="input-control"
                        type="password"
                        id="reg-password"
                        name="password"
                        autocomplete="new-password"
                        enterkeyhint="done"
                        minlength="8"
                        pattern="(?=.*\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[\W_]).{8,64}"
                        aria-describedby="reg-password-rules"
                        data-error="reg-password-error"
                        required>
                    <button
                        type="button"
                        class="toggle-password-btn"
                        data-target="reg-password"
                        aria-pressed="false"
                        aria-label="Show password">Show</button>
                </div>
                <div id="reg-password-error" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Password must meet all requirements listed above.
                </div>
            </div>

            <button type="submit" class="btn btn-primary" style="width: 100%; margin-top: 0.35rem;">
                Create Student Account
            </button>
        </form>

        <p style="margin: 1.15rem 0 0; font-size: 0.9rem; color: var(--text-muted); text-align: center;">
            Already registered?
            <a href="${pageContext.request.contextPath}/login"><strong>Sign in here</strong></a>
        </p>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
