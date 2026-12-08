<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="Admin Dashboard" />
<c:set var="activeNav" value="admin" />
<%@ include file="/WEB-INF/jspf/header.jspf" %>

<div class="page-header">
    <div>
        <h1 class="page-title">Administrator Dashboard</h1>
        <p class="page-subtitle">
            Manage courses, inspect all student enrollments, and review Stream-aggregated course-wise reports.
        </p>
    </div>
    <button type="button" id="btn-add-course" class="btn btn-primary">
        + Add New Course
    </button>
</div>

<section class="stats-grid" aria-label="Enrollment metrics">
    <div class="stat-card">
        <div class="stat-label">Total Courses</div>
        <div class="stat-value"><c:out value="${totalCourses}" /></div>
        <div class="stat-meta"><c:out value="${totalSeats}" /> total seats configured</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Registered Students</div>
        <div class="stat-value"><c:out value="${totalStudents}" /></div>
        <div class="stat-meta">Active student accounts</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Total Enrollments</div>
        <div class="stat-value"><c:out value="${totalRegistrations}" /></div>
        <div class="stat-meta"><c:out value="${totalAvailableSeats}" /> seats still open</div>
    </div>
    <div class="stat-card">
        <div class="stat-label">Seat Occupancy</div>
        <div class="stat-value"><c:out value="${overallOccupancyPercent}" />%</div>
        <progress class="occupancy-bar" value="${overallOccupancyPercent}" max="100" aria-hidden="true"></progress>
    </div>
</section>

<!-- Interactive Tabs powered by jQuery -->
<div class="tab-bar" role="tablist" aria-label="Admin management sections">
    <button type="button" class="tab-btn active" role="tab" aria-selected="true"
            data-tab="panel-courses">
        Manage Courses (${totalCourses})
    </button>
    <button type="button" class="tab-btn" role="tab" aria-selected="false"
            data-tab="panel-students">
        Students &amp; Enrollments (${totalStudents})
    </button>
    <button type="button" class="tab-btn" role="tab" aria-selected="false"
            data-tab="panel-reports">
        Course-Wise Report (Collections + Streams)
    </button>
</div>

<!-- ====================================================================== -->
<!-- TAB 1: Manage Courses (Add / Update / Delete)                          -->
<!-- ====================================================================== -->
<section id="panel-courses" class="tab-panel active" role="tabpanel">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Course Catalog Management</h2>
            <input type="search"
                   class="input-control js-table-filter"
                   data-target="#admin-courses-table"
                   placeholder="Quick filter courses..."
                   aria-label="Filter courses table"
                   style="max-width: 260px;">
        </div>

        <div tabindex="0" role="region" aria-labelledby="admin-courses-caption" class="table-wrapper">
            <table id="admin-courses-table" class="data-table">
                <caption id="admin-courses-caption" class="visually-hidden">
                    Manage college courses
                </caption>
                <thead>
                <tr>
                    <th scope="col">ID</th>
                    <th scope="col">Course Name</th>
                    <th scope="col">Instructor</th>
                    <th scope="col">Duration</th>
                    <th scope="col">Seats (Avail / Total)</th>
                    <th scope="col">Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="course" items="${courses}">
                    <tr>
                        <td data-label="ID">#${course.id}</td>
                        <th scope="row"><c:out value="${course.name}" /></th>
                        <td data-label="Instructor"><c:out value="${course.instructor}" /></td>
                        <td data-label="Duration"><c:out value="${course.duration}" /></td>
                        <td data-label="Seats">
                            <span class="badge ${course.availableSeats == 0 ? 'badge-full' : (course.availableSeats <= 3 ? 'badge-limited' : 'badge-available')}">
                                ${course.availableSeats} / ${course.totalSeats}
                            </span>
                        </td>
                        <td data-label="Actions">
                            <div class="actions-cell">
                                <button type="button"
                                        class="btn btn-secondary btn-sm js-edit-course"
                                        data-id="${course.id}"
                                        data-name="${fn:escapeXml(course.name)}"
                                        data-instructor="${fn:escapeXml(course.instructor)}"
                                        data-duration="${fn:escapeXml(course.duration)}"
                                        data-total-seats="${course.totalSeats}">
                                    Edit
                                </button>
                                <button type="button"
                                        class="btn btn-outline-danger btn-sm js-delete-course"
                                        data-id="${course.id}"
                                        data-name="${fn:escapeXml(course.name)}">
                                    Delete
                                </button>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</section>

<!-- ====================================================================== -->
<!-- TAB 2: All Students & Their Registered Courses                         -->
<!-- ====================================================================== -->
<section id="panel-students" class="tab-panel" role="tabpanel">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">All Students &amp; Registered Courses</h2>
            <input type="search"
                   class="input-control js-table-filter"
                   data-target="#admin-students-table"
                   placeholder="Filter by student or course..."
                   aria-label="Filter students table"
                   style="max-width: 260px;">
        </div>

        <div tabindex="0" role="region" aria-labelledby="admin-students-caption" class="table-wrapper">
            <table id="admin-students-table" class="data-table">
                <caption id="admin-students-caption" class="visually-hidden">
                    Students and their enrolled courses
                </caption>
                <thead>
                <tr>
                    <th scope="col">Student Name</th>
                    <th scope="col">Email</th>
                    <th scope="col">Mobile</th>
                    <th scope="col">Enrolled Count</th>
                    <th scope="col">Registered Courses</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="student" items="${students}">
                    <c:set var="studentRegs" value="${studentRegistrationsMap[student.id]}" />
                    <tr>
                        <th scope="row"><c:out value="${student.name}" /></th>
                        <td data-label="Email"><c:out value="${student.email}" /></td>
                        <td data-label="Mobile"><c:out value="${student.mobile}" /></td>
                        <td data-label="Enrolled Count">
                            <span class="badge ${empty studentRegs ? 'badge-limited' : 'badge-enrolled'}">
                                ${fn:length(studentRegs)}
                            </span>
                        </td>
                        <td data-label="Registered Courses">
                            <c:choose>
                                <c:when test="${empty studentRegs}">
                                    <span style="color: var(--text-light); font-style: italic;">No courses yet</span>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="reg" items="${studentRegs}">
                                        <span class="badge-chip">
                                            <c:out value="${reg.courseName}" />
                                        </span>
                                    </c:forEach>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</section>

<!-- ====================================================================== -->
<!-- TAB 3: Course-Wise Registration Report (Collections + Streams)         -->
<!-- ====================================================================== -->
<section id="panel-reports" class="tab-panel" role="tabpanel">
    <div class="card">
        <div class="card-header">
            <div>
                <h2 class="card-title">Course-Wise Registration Report</h2>
                <p class="page-subtitle" style="margin: 0.15rem 0 0;">
                    Grouped via <code>Collectors.groupingBy(Registration::getCourseId)</code> and sorted by enrollment count descending.
                </p>
            </div>
            <input type="search"
                   class="input-control js-table-filter"
                   data-target="#admin-report-table"
                   placeholder="Filter report..."
                   aria-label="Filter course-wise report"
                   style="max-width: 240px;">
        </div>

        <div tabindex="0" role="region" aria-labelledby="admin-report-caption" class="table-wrapper">
            <table id="admin-report-table" class="data-table">
                <caption id="admin-report-caption" class="visually-hidden">
                    Course-wise enrollment report
                </caption>
                <thead>
                <tr>
                    <th scope="col">Course</th>
                    <th scope="col">Instructor &amp; Duration</th>
                    <th scope="col">Enrolled / Capacity</th>
                    <th scope="col">Occupancy</th>
                    <th scope="col">Registered Students</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="rep" items="${courseReports}">
                    <tr>
                        <th scope="row"><c:out value="${rep.course.name}" /></th>
                        <td data-label="Instructor & Duration">
                            <c:out value="${rep.course.instructor}" />
                            <br>
                            <small style="color: var(--text-light);"><c:out value="${rep.course.duration}" /></small>
                        </td>
                        <td data-label="Enrolled / Capacity">
                            <strong>${rep.registeredCount}</strong> / ${rep.course.totalSeats}
                            <div style="font-size: 0.8rem; color: var(--text-light);">
                                ${rep.course.availableSeats} available
                            </div>
                        </td>
                        <td data-label="Occupancy">
                            <span>${rep.occupancyPercent}%</span>
                            <progress class="occupancy-bar ${rep.course.full ? 'full' : ''}"
                                      value="${rep.occupancyPercent}" max="100" aria-hidden="true"></progress>
                        </td>
                        <td data-label="Registered Students">
                            <c:choose>
                                <c:when test="${empty rep.registrations}">
                                    <span style="color: var(--text-light); font-style: italic;">No enrollments yet</span>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="reg" items="${rep.registrations}">
                                        <span class="badge-chip" title="Registered on ${reg.registrationDate}">
                                            <c:out value="${reg.studentName}" />
                                        </span>
                                    </c:forEach>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</section>

<!-- Native Modal Dialog: Add / Update Course -->
<dialog id="course-dialog" closedby="any" aria-labelledby="course-dialog-title">
    <div class="dialog-header">
        <h1 id="course-dialog-title">Add New Course</h1>
        <button type="button" class="alert-close js-close-dialog" aria-label="Close dialog">&times;</button>
    </div>
    <form id="course-modal-form" action="${pageContext.request.contextPath}/admin/course" method="post" novalidate>
        <input type="hidden" id="course-form-action" name="action" value="add">
        <input type="hidden" id="course-id" name="id" value="">

        <div class="dialog-body">
            <div class="field">
                <label for="course-name">Course Name</label>
                <input class="input-control" type="text" id="course-name" name="name"
                       required minlength="2" maxlength="150" data-error="course-name-err" autofocus>
                <div id="course-name-err" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Course name must be at least 2 characters.
                </div>
            </div>

            <div class="field">
                <label for="course-instructor">Instructor Name</label>
                <input class="input-control" type="text" id="course-instructor" name="instructor"
                       required minlength="2" maxlength="100" data-error="course-inst-err">
                <div id="course-inst-err" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Instructor name must be at least 2 characters.
                </div>
            </div>

            <div class="field">
                <label for="course-duration">Duration</label>
                <span id="course-duration-hint" class="hint">Example: 4 Weeks, 6 Weeks, 12 Weeks</span>
                <input class="input-control" type="text" id="course-duration" name="duration"
                       required minlength="2" maxlength="50"
                       aria-describedby="course-duration-hint" data-error="course-dur-err">
                <div id="course-dur-err" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Enter course duration.
                </div>
            </div>

            <div class="field" style="margin-bottom: 0;">
                <label for="course-seats">Total Seats</label>
                <span id="course-seats-hint" class="hint">Must be at least the number of currently enrolled students (1–500)</span>
                <input class="input-control" type="number" id="course-seats" name="totalSeats"
                       required min="1" max="500" inputmode="numeric"
                       aria-describedby="course-seats-hint" data-error="course-seats-err">
                <div id="course-seats-err" class="error-msg">
                    <span role="img" aria-label="Error">&#9888;</span> Total seats must be between 1 and 500.
                </div>
            </div>
        </div>

        <div class="dialog-footer">
            <button type="button" class="btn btn-secondary js-close-dialog">Cancel</button>
            <button type="submit" id="course-submit-btn" class="btn btn-primary">Create Course</button>
        </div>
    </form>
</dialog>

<!-- Native Modal Dialog: Delete Course Confirmation -->
<dialog id="delete-course-dialog" closedby="any" aria-labelledby="delete-course-title">
    <div class="dialog-header">
        <h1 id="delete-course-title">Delete Course?</h1>
        <button type="button" class="alert-close js-close-dialog" aria-label="Close dialog">&times;</button>
    </div>
    <form action="${pageContext.request.contextPath}/admin/course" method="post">
        <input type="hidden" name="action" value="delete">
        <input type="hidden" id="delete-course-id" name="id" value="">
        <div class="dialog-body">
            <p style="margin: 0;">
                Are you sure you want to permanently delete <strong id="delete-course-name"></strong>?
                Any existing student registrations for this course will also be removed.
            </p>
        </div>
        <div class="dialog-footer">
            <button type="button" class="btn btn-secondary js-close-dialog" autofocus>Cancel</button>
            <button type="submit" class="btn btn-danger">Delete Course</button>
        </div>
    </form>
</dialog>

<%@ include file="/WEB-INF/jspf/footer.jspf" %>
