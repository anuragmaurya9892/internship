<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Available Courses" />
<c:set var="activeNav" value="courses" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-header">
    <div>
        <h1 class="page-title">Available Courses</h1>
        <p class="page-subtitle">
            Filter courses by duration or open seats (Java Stream API) and sort using Comparator.
            Check live seats via AJAX before confirming enrollment.
        </p>
    </div>
    <c:if test="${not sessionScope.loggedUser.admin}">
        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/mycourses">
            My Registered Courses (${fn:length(registeredCourseIds)})
        </a>
    </c:if>
</div>

<div class="stats-grid">
    <div class="stat-card">
        <div class="stat-label">Total Catalog Courses</div>
        <div class="stat-value"><c:out value="${totalCatalogCount}" /></div>
        <div class="stat-meta">Active semester offerings</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Open for Registration</div>
        <div class="stat-value"><c:out value="${openCourseCount}" /></div>
        <div class="stat-meta">Courses with seats &gt; 0</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Showing After Filters</div>
        <div class="stat-value">${fn:length(courses)}</div>
        <div class="stat-meta">Filtered via Stream API</div>
    </div>
    <c:if test="${not sessionScope.loggedUser.admin}">
        <div class="stat-card">
            <div class="stat-label">Your Enrolled Courses</div>
            <div class="stat-value">${fn:length(registeredCourseIds)}</div>
            <div class="stat-meta">Duplicate enrollment prevented</div>
        </div>
    </c:if>
</div>

<section class="card" style="margin-bottom: 1.35rem;" aria-label="Course filters">
    <form class="filter-bar" action="${pageContext.request.contextPath}/courses" method="get">
        <div>
            <label for="filter-search" style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:0.25rem;">
                Search Course or Instructor
            </label>
            <input
                class="input-control"
                type="search"
                id="filter-search"
                name="search"
                value="${fn:escapeXml(search)}"
                placeholder="e.g., Java, JDBC, Prof. Menon"
                enterkeyhint="search">
        </div>

        <div>
            <label for="filter-duration" style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:0.25rem;">
                Duration
            </label>
            <select class="select-control" id="filter-duration" name="duration">
                <option value="">All Durations</option>
                <c:forEach var="dur" items="${durations}">
                    <c:choose>
                        <c:when test="${selectedDuration == dur}">
                            <option value="${fn:escapeXml(dur)}" selected="selected"><c:out value="${dur}" /></option>
                        </c:when>
                        <c:otherwise>
                            <option value="${fn:escapeXml(dur)}"><c:out value="${dur}" /></option>
                        </c:otherwise>
                    </c:choose>
                </c:forEach>
            </select>
        </div>

        <div>
            <label for="filter-sort" style="display:block; font-size:0.84rem; font-weight:600; margin-bottom:0.25rem;">
                Sort By (Comparator)
            </label>
            <select class="select-control" id="filter-sort" name="sortBy">
                <c:choose>
                    <c:when test="${sortBy == 'name'}"><option value="name" selected="selected">Course Name (A–Z)</option></c:when>
                    <c:otherwise><option value="name">Course Name (A–Z)</option></c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${sortBy == 'seats_desc'}"><option value="seats_desc" selected="selected">Available Seats (High → Low)</option></c:when>
                    <c:otherwise><option value="seats_desc">Available Seats (High → Low)</option></c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${sortBy == 'seats_asc'}"><option value="seats_asc" selected="selected">Available Seats (Low → High)</option></c:when>
                    <c:otherwise><option value="seats_asc">Available Seats (Low → High)</option></c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${sortBy == 'duration'}"><option value="duration" selected="selected">Duration (Shortest First)</option></c:when>
                    <c:otherwise><option value="duration">Duration (Shortest First)</option></c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${sortBy == 'instructor'}"><option value="instructor" selected="selected">Instructor Name (A–Z)</option></c:when>
                    <c:otherwise><option value="instructor">Instructor Name (A–Z)</option></c:otherwise>
                </c:choose>
            </select>
        </div>

        <label class="checkbox-inline" for="filter-available">
            <c:choose>
                <c:when test="${availableOnly}">
                    <input type="checkbox" id="filter-available" name="availableOnly" value="true" checked="checked">
                </c:when>
                <c:otherwise>
                    <input type="checkbox" id="filter-available" name="availableOnly" value="true">
                </c:otherwise>
            </c:choose>
            <span>Available Seats Only</span>
        </label>

        <div style="display: flex; gap: 0.45rem;">
            <button type="submit" class="btn btn-primary">Apply</button>
            <a class="btn btn-secondary" href="${pageContext.request.contextPath}/courses">Reset</a>
        </div>
    </form>
</section>

<c:choose>
    <c:when test="${empty courses}">
        <div class="card empty-state">
            <h2>No matching courses found</h2>
            <p>Try adjusting your search keyword, duration, or seat availability filter.</p>
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/courses">Show All Courses</a>
        </div>
    </c:when>
    <c:otherwise>
        <div tabindex="0" role="region" aria-labelledby="courses-table-caption" class="table-wrapper">
            <table class="data-table">
                <caption id="courses-table-caption" class="visually-hidden">
                    Available college courses with live seat availability
                </caption>
                <thead>
                <tr>
                    <th scope="col">Course Name</th>
                    <th scope="col">Instructor</th>
                    <th scope="col">Duration</th>
                    <th scope="col">Seat Availability</th>
                    <th scope="col">Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="course" items="${courses}">
                    <c:set var="alreadyEnrolled" value="${registeredCourseIds.contains(course.id)}" />
                    <tr>
                        <th scope="row">
                            <c:out value="${course.name}" />
                            <c:if test="${alreadyEnrolled}">
                                <span class="badge badge-enrolled" style="margin-left: 0.4rem;">Registered</span>
                            </c:if>
                        </th>
                        <td data-label="Instructor"><c:out value="${course.instructor}" /></td>
                        <td data-label="Duration"><c:out value="${course.duration}" /></td>
                        <td data-label="Seat Availability">
                            <c:choose>
                                <c:when test="${course.availableSeats == 0}">
                                    <span class="badge badge-full js-seat-badge">
                                        Full (0 / ${course.totalSeats})
                                    </span>
                                </c:when>
                                <c:when test="${course.availableSeats <= 3}">
                                    <span class="badge badge-limited js-seat-badge">
                                        ${course.availableSeats} / ${course.totalSeats} left
                                    </span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge badge-available js-seat-badge">
                                        ${course.availableSeats} / ${course.totalSeats} seats
                                    </span>
                                </c:otherwise>
                            </c:choose>
                            <progress class="occupancy-bar ${course.full ? 'full' : ''}"
                                      value="${course.occupancyPercent}" max="100" aria-hidden="true"></progress>
                        </td>
                        <td data-label="Actions">
                            <div class="actions-cell">
                                <button type="button"
                                        class="btn btn-secondary btn-sm js-check-seats"
                                        data-course-id="${course.id}">
                                    Check Live Seats
                                </button>

                                <c:choose>
                                    <c:when test="${sessionScope.loggedUser.admin}">
                                        <a class="btn btn-primary btn-sm"
                                           href="${pageContext.request.contextPath}/admin/dashboard">
                                            Manage in Admin
                                        </a>
                                    </c:when>
                                    <c:when test="${alreadyEnrolled}">
                                        <a class="btn btn-secondary btn-sm"
                                           href="${pageContext.request.contextPath}/mycourses">
                                            View in My Courses
                                        </a>
                                    </c:when>
                                    <c:when test="${course.availableSeats == 0}">
                                        <button type="button" class="btn btn-secondary btn-sm" disabled>
                                            Course Full
                                        </button>
                                    </c:when>
                                    <c:otherwise>
                                        <button type="button"
                                                class="btn btn-primary btn-sm js-open-enroll"
                                                data-course-id="${course.id}"
                                                data-course-name="${fn:escapeXml(course.name)}"
                                                data-course-instructor="${fn:escapeXml(course.instructor)}"
                                                data-course-duration="${fn:escapeXml(course.duration)}">
                                            Register
                                        </button>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<!-- Native Modal Dialog for Confirming Course Registration -->
<dialog id="enroll-dialog" closedby="any" aria-labelledby="enroll-dialog-title">
    <div class="dialog-header">
        <h1 id="enroll-dialog-title">Confirm Course Registration</h1>
        <button type="button" class="alert-close js-close-dialog" aria-label="Close dialog">&times;</button>
    </div>
    <form action="${pageContext.request.contextPath}/enroll" method="post">
        <input type="hidden" name="action" value="register">
        <input type="hidden" name="returnTo" value="/courses">
        <input type="hidden" id="enroll-course-id" name="courseId" value="">
        <div class="dialog-body">
            <p style="margin-top: 0;">
                You are registering for:
                <br>
                <strong id="enroll-course-summary"></strong>
            </p>
            <div id="enroll-live-status" class="live-seat-status" role="status">
                Checking live seat availability...
            </div>
        </div>
        <div class="dialog-footer">
            <button type="button" class="btn btn-secondary js-close-dialog">Cancel</button>
            <button type="submit" id="enroll-confirm-btn" class="btn btn-primary" autofocus>
                Confirm Registration
            </button>
        </div>
    </form>
</dialog>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
