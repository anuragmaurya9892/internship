<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Error" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="auth-wrapper">
    <div class="card empty-state">
        <h1 style="margin: 0 0 0.5rem; font-size: 1.6rem;">
            <c:choose>
                <c:when test="${requestScope['jakarta.servlet.error.status_code'] == 404}">
                    404 &mdash; Page Not Found
                </c:when>
                <c:when test="${requestScope['jakarta.servlet.error.status_code'] == 403}">
                    403 &mdash; Access Denied
                </c:when>
                <c:otherwise>
                    Something Went Wrong
                </c:otherwise>
            </c:choose>
        </h1>
        <p style="margin-bottom: 1.5rem;">
            <c:out value="${requestScope.errorMessage}"
                   default="We couldn't complete your request right now. Please try again or return to the home page." />
        </p>
        <div style="display: flex; justify-content: center; gap: 0.65rem; flex-wrap: wrap;">
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/index.jsp">Go to Home</a>
            <c:if test="${not empty sessionScope.loggedUser}">
                <a class="btn btn-secondary"
                   href="${pageContext.request.contextPath}${sessionScope.loggedUser.admin ? '/admin/dashboard' : '/courses'}">
                    Return to Portal
                </a>
            </c:if>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
