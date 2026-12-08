<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Register Business — MSME Pulse</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css">
</head>
<body class="auth-page">
<div class="auth-card auth-wide">
    <div class="auth-header">
        <span class="brand-mark" aria-hidden="true" style="margin: 0 auto;">MP</span>
        <h1>Create Business Account</h1>
        <p>Start tracking inventory, sales, purchases, expenses, and insights in minutes.</p>
    </div>

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>

    <form id="register-form" method="post" action="${pageContext.request.contextPath}/register">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

        <div class="form-grid">
            <div class="field">
                <label for="businessName">Business Name</label>
                <input type="text" id="businessName" name="businessName" required minlength="2" maxlength="150"
                       value="<c:out value='${businessName}'/>" data-error="businessName-error">
                <div id="businessName-error" class="error-msg <c:if test='${not empty fieldErrors.businessName}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.businessName ? 'Enter your business name (2–150 characters).' : fieldErrors.businessName}"/>
                </div>
            </div>

            <div class="field">
                <label for="businessType">Business Type</label>
                <select id="businessType" name="businessType" required data-error="businessType-error">
                    <option value="">-- Select Type --</option>
                    <option value="Retail Store" <c:if test="${businessType eq 'Retail Store'}">selected</c:if>>Retail Store</option>
                    <option value="Wholesale &amp; Retail" <c:if test="${businessType eq 'Wholesale & Retail'}">selected</c:if>>Wholesale &amp; Retail</option>
                    <option value="Distributor" <c:if test="${businessType eq 'Distributor'}">selected</c:if>>Distributor</option>
                    <option value="Manufacturing MSME" <c:if test="${businessType eq 'Manufacturing MSME'}">selected</c:if>>Manufacturing MSME</option>
                    <option value="Services &amp; Supplies" <c:if test="${businessType eq 'Services & Supplies'}">selected</c:if>>Services &amp; Supplies</option>
                </select>
                <div id="businessType-error" class="error-msg <c:if test='${not empty fieldErrors.businessType}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.businessType ? 'Please select your business type.' : fieldErrors.businessType}"/>
                </div>
            </div>

            <div class="field">
                <label for="ownerName">Owner Full Name</label>
                <input type="text" id="ownerName" name="ownerName" required minlength="2" maxlength="120"
                       autocomplete="name" value="<c:out value='${ownerName}'/>" data-error="ownerName-error">
                <div id="ownerName-error" class="error-msg <c:if test='${not empty fieldErrors.ownerName}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.ownerName ? 'Enter the owner full name.' : fieldErrors.ownerName}"/>
                </div>
            </div>

            <div class="field">
                <label for="mobile">Mobile Number</label>
                <span id="mobile-hint" class="hint">Example: +91-9822011223</span>
                <input type="tel" id="mobile" name="mobile" required pattern="[0-9+\-\s()]{7,20}"
                       autocomplete="tel" value="<c:out value='${mobile}'/>"
                       aria-describedby="mobile-hint" data-error="mobile-error">
                <div id="mobile-error" class="error-msg <c:if test='${not empty fieldErrors.mobile}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.mobile ? 'Enter a valid mobile number (7–20 characters).' : fieldErrors.mobile}"/>
                </div>
            </div>

            <div class="field full">
                <label for="email">Work Email Address</label>
                <span id="reg-email-hint" class="hint">Used for signing in to your account</span>
                <input type="email" id="email" name="email" required maxlength="190" autocomplete="email"
                       value="<c:out value='${email}'/>"
                       aria-describedby="reg-email-hint" data-error="reg-email-error">
                <div id="reg-email-error" class="error-msg <c:if test='${not empty fieldErrors.email}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.email ? 'Enter a valid email address.' : fieldErrors.email}"/>
                </div>
            </div>

            <div class="field full">
                <label for="address">Business Address (Optional)</label>
                <input type="text" id="address" name="address" maxlength="255"
                       value="<c:out value='${address}'/>">
            </div>

            <div class="field">
                <label for="password">Password</label>
                <span id="pwd-hint" class="hint">At least 8 characters with letters and numbers</span>
                <input type="password" id="password" name="password" required minlength="8"
                       pattern="(?=.*[A-Za-z])(?=.*\d).{8,}" autocomplete="new-password"
                       aria-describedby="pwd-hint" data-error="password-error">
                <div id="password-error" class="error-msg <c:if test='${not empty fieldErrors.password}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.password ? 'Password must be at least 8 characters with both letters and numbers.' : fieldErrors.password}"/>
                </div>
            </div>

            <div class="field">
                <label for="confirmPassword">Confirm Password</label>
                <span id="cpwd-hint" class="hint">Re-enter your password</span>
                <input type="password" id="confirmPassword" name="confirmPassword" required minlength="8"
                       autocomplete="new-password" aria-describedby="cpwd-hint" data-error="confirmPassword-error">
                <div id="confirmPassword-error" class="error-msg <c:if test='${not empty fieldErrors.confirmPassword}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.confirmPassword ? 'Please confirm your password.' : fieldErrors.confirmPassword}"/>
                </div>
            </div>
        </div>

        <button type="submit" class="btn btn-primary" style="inline-size: 100%; padding: 0.65rem; margin-block-start: 0.5rem;">
            Create Business Account
        </button>
    </form>

    <p style="text-align: center; margin-block-start: 1rem; font-size: 0.88rem;">
        Already registered? <a href="${pageContext.request.contextPath}/login"><strong>Sign in</strong></a>
    </p>
</div>
<script src="${pageContext.request.contextPath}/assets/js/jquery-3.7.1.min.js"></script>
<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>
