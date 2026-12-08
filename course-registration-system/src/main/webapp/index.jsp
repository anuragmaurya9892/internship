<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Welcome" />
<c:set var="activeNav" value="home" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<section class="hero">
    <span class="hero-eyebrow">College Academic Portal</span>
    <h1>Online Student Course Registration &amp; Management System</h1>
    <p>
        Browse college courses with real-time seat availability, register atomically without seat conflicts,
        manage your enrolled schedule, and track course-wise enrollment analytics in one unified web portal.
    </p>

    <div class="hero-actions">
        <c:choose>
            <c:when test="${not empty sessionScope.loggedUser}">
                <c:choose>
                    <c:when test="${sessionScope.loggedUser.admin}">
                        <a class="btn btn-accent" href="${pageContext.request.contextPath}/admin/dashboard">
                            Open Admin Dashboard
                        </a>
                        <a class="btn btn-ghost-light" href="${pageContext.request.contextPath}/courses">
                            Browse Course Catalog
                        </a>
                    </c:when>
                    <c:otherwise>
                        <a class="btn btn-accent" href="${pageContext.request.contextPath}/courses">
                            Browse Available Courses
                        </a>
                        <a class="btn btn-ghost-light" href="${pageContext.request.contextPath}/mycourses">
                            View My Courses
                        </a>
                    </c:otherwise>
                </c:choose>
            </c:when>
            <c:otherwise>
                <a class="btn btn-accent" href="${pageContext.request.contextPath}/register">
                    Register as a Student
                </a>
                <a class="btn btn-ghost-light" href="${pageContext.request.contextPath}/login">
                    Sign In to Portal
                </a>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<section class="feature-grid" aria-label="System highlights">
    <article class="card feature-card">
        <span class="feature-tag">JDBC Transactions + DAO</span>
        <h2>Concurrency-Safe Seat Locking</h2>
        <p>
            Every enrollment runs inside a database transaction with row-level locking
            (<code>SELECT ... FOR UPDATE</code>), guaranteeing zero overselling and preventing duplicate registrations.
        </p>
    </article>

    <article class="card feature-card">
        <span class="feature-tag">Collections, Streams &amp; Generics</span>
        <h2>Dynamic Filtering &amp; Reports</h2>
        <p>
            Students filter courses by keyword, duration, or seat availability and sort via
            <code>Comparator</code>. Administrators view Stream-aggregated course-wise enrollment reports.
        </p>
    </article>

    <article class="card feature-card">
        <span class="feature-tag">Servlets, Filters &amp; Sessions</span>
        <h2>Role-Based Access Protection</h2>
        <p>
            <code>AuthenticationFilter</code> protects student and administrator routes with
            <code>HttpSession</code> checks, cache-control headers, and salted SHA-256 password verification.
        </p>
    </article>

    <article class="card feature-card">
        <span class="feature-tag">JSP + JSTL + jQuery AJAX</span>
        <h2>Interactive Live Seat Checks</h2>
        <p>
            jQuery powers real-time form validation, accessible native modal dialogs,
            and live AJAX seat availability checks against <code>/api/seats</code> before committing enrollment.
        </p>
    </article>
</section>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
