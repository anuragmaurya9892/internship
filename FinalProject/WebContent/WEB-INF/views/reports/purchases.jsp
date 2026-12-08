<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Purchase Report"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Purchase Report</h1>
        <p class="page-subtitle">Supplier spend summary and purchase orders from <c:out value="${fromDate}"/> to <c:out value="${toDate}"/>.</p>
    </div>
    <a href="${pageContext.request.contextPath}/reports/export?type=purchases&amp;from=${fromDate}&amp;to=${toDate}" class="btn btn-primary">Export CSV</a>
</div>

<%@ include file="/WEB-INF/views/reports/tabs.jspf" %>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/reports/purchases" class="filter-bar" style="margin-block-end: 0;">
        <div class="filter-group">
            <label for="from">From Date</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">To Date</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <div class="filter-group">
            <label for="status">Status</label>
            <select id="status" name="status">
                <option value="ALL" <c:if test="${status eq 'ALL'}">selected</c:if>>All</option>
                <option value="RECEIVED" <c:if test="${status eq 'RECEIVED'}">selected</c:if>>RECEIVED</option>
                <option value="DRAFT" <c:if test="${status eq 'DRAFT'}">selected</c:if>>DRAFT</option>
                <option value="CANCELLED" <c:if test="${status eq 'CANCELLED'}">selected</c:if>>CANCELLED</option>
            </select>
        </div>
        <button type="submit" class="btn btn-primary">Run Report</button>
    </form>
</div>

<section class="kpi-grid">
    <div class="kpi-card kpi-success">
        <div class="kpi-label">Received Purchases</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${receivedTotal}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Pending Draft Orders</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${draftTotal}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Total Orders Listed</div>
        <div class="kpi-value"><c:out value="${purchases.size()}"/></div>
    </div>
</section>

<c:if test="${not empty supplierTotals}">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Purchase Volume by Supplier (Non-Cancelled)</h2>
        </div>
        <div class="hbar-list">
            <c:forEach var="st" items="${supplierTotals}">
                <div class="hbar-item">
                    <div class="hbar-meta">
                        <span><strong><c:out value="${st.category}"/></strong> (<c:out value="${st.count}"/> order(s))</span>
                        <span>&#8377;<fmt:formatNumber value="${st.total}" minFractionDigits="2" maxFractionDigits="2"/></span>
                    </div>
                    <div class="hbar-track"><div class="hbar-fill" style="inline-size: ${st.barPercent}%;"></div></div>
                </div>
            </c:forEach>
        </div>
    </div>
</c:if>

<div class="card">
    <div tabindex="0" role="region" aria-label="Purchase Report Rows" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">Purchase #</th>
                <th scope="col">Date</th>
                <th scope="col">Supplier</th>
                <th scope="col">Status</th>
                <th scope="col" class="num">Total Amount</th>
                <th scope="col">Received At</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty purchases}">
                    <tr><td colspan="6" class="empty-state">No purchases found in this date range.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="po" items="${purchases}">
                        <tr>
                            <td><a href="${pageContext.request.contextPath}/purchases/detail?id=${po.id}"><strong><c:out value="${po.purchaseNumber}"/></strong></a></td>
                            <td><c:out value="${po.formattedPurchaseDate}"/></td>
                            <td><c:out value="${po.supplierName}"/></td>
                            <td><span class="badge ${po.status eq 'RECEIVED' ? 'badge-success' : (po.status eq 'DRAFT' ? 'badge-warning' : 'badge-neutral')}"><c:out value="${po.status}"/></span></td>
                            <td class="num"><strong>&#8377;<fmt:formatNumber value="${po.totalAmount}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                            <td><c:out value="${empty po.formattedReceivedAt ? '—' : po.formattedReceivedAt}"/></td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
