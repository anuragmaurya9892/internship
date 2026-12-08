<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="My Courses" />
<c:set var="activeNav" value="mycourses" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-header">
    <div>
        <h1 class="page-title">My Registered Courses</h1>
        <p class="page-subtitle">
            Review your confirmed course schedule. Dropping a course releases the seat transactionally.
        </p>
    </div>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/courses">
        Browse Available Courses
    </a>
</div>

<c:choose>
    <c:when test="${empty myRegistrations}">
        <div class="card empty-state">
            <h2>You have not registered for any courses yet</h2>
            <p>Explore the course catalog to filter available offerings and reserve your seat.</p>
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/courses">
                Explore Available Courses
            </a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="stats-grid" style="grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));">
            <div class="stat-card">
                <div class="stat-label">Enrolled Courses</div>
                <div class="stat-value">${fn:length(myRegistrations)}</div>
                <div class="stat-meta">Confirmed active enrollments</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Student Email</div>
                <div class="stat-value" style="font-size: 1.05rem; margin-top: 0.6rem;">
                    <c:out value="${sessionScope.loggedUser.email}" />
                </div>
                <div class="stat-meta">Mobile: <c:out value="${sessionScope.loggedUser.mobile}" /></div>
            </div>
        </div>

        <div tabindex="0" role="region" aria-labelledby="mycourses-table-caption" class="table-wrapper">
            <table class="data-table">
                <caption id="mycourses-table-caption" class="visually-hidden">
                    Courses you are currently registered for
                </caption>
                <thead>
                <tr>
                    <th scope="col">Course Name</th>
                    <th scope="col">Instructor</th>
                    <th scope="col">Duration</th>
                    <th scope="col">Registered On</th>
                    <th scope="col">Action</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="reg" items="${myRegistrations}">
                    <tr>
                        <th scope="row"><c:out value="${reg.courseName}" /></th>
                        <td data-label="Instructor"><c:out value="${reg.courseInstructor}" /></td>
                        <td data-label="Duration"><c:out value="${reg.courseDuration}" /></td>
                        <td data-label="Registered On">
                            <fmt:formatDate value="${reg.registrationDate}" pattern="dd MMM yyyy, hh:mm a" />
                        </td>
                        <td data-label="Action">
                            <button type="button"
                                    class="btn btn-outline-danger btn-sm js-open-drop"
                                    data-course-id="${reg.courseId}"
                                    data-course-name="${fn:escapeXml(reg.courseName)}">
                                Drop Course
                            </button>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<!-- Native Modal Dialog for Dropping a Course -->
<dialog id="drop-dialog" closedby="any" aria-labelledby="drop-dialog-title">
    <div class="dialog-header">
        <h1 id="drop-dialog-title">Drop Registered Course?</h1>
        <button type="button" class="alert-close js-close-dialog" aria-label="Close dialog">&times;</button>
    </div>
    <form action="${pageContext.request.contextPath}/enroll" method="post">
        <input type="hidden" name="action" value="drop">
        <input type="hidden" name="returnTo" value="/mycourses">
        <input type="hidden" id="drop-course-id" name="courseId" value="">
        <div class="dialog-body">
            <p style="margin: 0;">
                Are you sure you want to drop <strong id="drop-course-name"></strong>?
                Your seat will immediately become available to other students.
            </p>
        </div>
        <div class="dialog-footer">
            <button type="button" class="btn btn-secondary js-close-dialog" autofocus>Keep Course</button>
            <button type="submit" class="btn btn-danger">Drop Course</button>
        </div>
    </form>
</dialog>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
