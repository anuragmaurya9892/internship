<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Registered Businesses (Admin)"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Registered Business Accounts</h1>
        <p class="page-subtitle">System Administrator console &mdash; monitor business accounts and manage account status.</p>
    </div>
</div>

<section class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Total Businesses</div>
        <div class="kpi-value"><c:out value="${businesses.size()}"/></div>
    </div>
    <div class="kpi-card kpi-success">
        <div class="kpi-label">Active Accounts</div>
        <div class="kpi-value"><c:out value="${activeCount}"/></div>
    </div>
    <div class="kpi-card kpi-danger">
        <div class="kpi-label">Suspended / Inactive</div>
        <div class="kpi-value"><c:out value="${suspendedCount}"/></div>
    </div>
</section>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/admin/businesses" class="filter-bar">
        <div class="filter-group" style="flex: 1;">
            <label for="search">Search Business Name, Type, or Email</label>
            <input type="text" id="search" name="search" value="<c:out value='${search}'/>" placeholder="Search...">
        </div>
        <div class="filter-group">
            <label for="status">Status</label>
            <select id="status" name="status">
                <option value="ALL" <c:if test="${status eq 'ALL'}">selected</c:if>>All</option>
                <option value="ACTIVE" <c:if test="${status eq 'ACTIVE'}">selected</c:if>>Active</option>
                <option value="SUSPENDED" <c:if test="${status eq 'SUSPENDED'}">selected</c:if>>Suspended</option>
                <option value="INACTIVE" <c:if test="${status eq 'INACTIVE'}">selected</c:if>>Inactive</option>
            </select>
        </div>
        <button type="submit" class="btn btn-primary">Filter</button>
    </form>

    <div tabindex="0" role="region" aria-label="Registered Businesses Table" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">ID</th>
                <th scope="col">Business Name</th>
                <th scope="col">Type</th>
                <th scope="col">Owner</th>
                <th scope="col" class="num">Products</th>
                <th scope="col">Registered</th>
                <th scope="col">Status</th>
                <th scope="col">Account Action</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty businesses}">
                    <tr><td colspan="8" class="empty-state">No registered business accounts found.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="b" items="${businesses}">
                        <tr>
                            <td>#<c:out value="${b.id}"/></td>
                            <td>
                                <strong><c:out value="${b.name}"/></strong>
                                <div style="font-size: 0.78rem; color: var(--text-subtle);"><c:out value="${b.phone}"/></div>
                            </td>
                            <td><c:out value="${b.businessType}"/></td>
                            <td>
                                <c:out value="${b.ownerName}"/>
                                <div style="font-size: 0.78rem; color: var(--text-subtle);"><c:out value="${b.ownerEmail}"/></div>
                            </td>
                            <td class="num"><c:out value="${b.productCount}"/></td>
                            <td><c:out value="${b.formattedCreatedAt}"/></td>
                            <td>
                                <span class="badge ${b.status eq 'ACTIVE' ? 'badge-success' : 'badge-danger'}">
                                    <c:out value="${b.status}"/>
                                </span>
                            </td>
                            <td class="actions-cell">
                                <a href="${pageContext.request.contextPath}/admin/messages?businessId=${b.id}"
                                   class="btn btn-secondary btn-sm">Message</a>
                                <form method="post" action="${pageContext.request.contextPath}/admin/businesses/status" class="inline-form">
                                    <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                    <input type="hidden" name="businessId" value="${b.id}">
                                    <c:choose>
                                        <c:when test="${b.status eq 'ACTIVE'}">
                                            <input type="hidden" name="status" value="SUSPENDED">
                                            <button type="submit" class="btn btn-danger btn-sm"
                                                    data-confirm="Suspend '${b.name}'? The business owner will be unable to log in until reactivated and will receive a notification email.">
                                                Suspend
                                            </button>
                                        </c:when>
                                        <c:otherwise>
                                            <input type="hidden" name="status" value="ACTIVE">
                                            <button type="submit" class="btn btn-success btn-sm">Activate</button>
                                        </c:otherwise>
                                    </c:choose>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
