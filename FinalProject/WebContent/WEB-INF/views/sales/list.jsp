<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Sales"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Sales Transactions</h1>
        <p class="page-subtitle">Period total: <strong>&#8377;<fmt:formatNumber value="${totalRevenue}" minFractionDigits="2" maxFractionDigits="2"/></strong> across <strong><c:out value="${sales.size()}"/></strong> sale(s).</p>
    </div>
    <div class="page-actions">
        <a href="${pageContext.request.contextPath}/reports/sales?from=${fromDate}&amp;to=${toDate}" class="btn btn-secondary">Sales Report</a>
        <a href="${pageContext.request.contextPath}/sales/new" class="btn btn-primary">+ Record Sale</a>
    </div>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/sales" class="filter-bar">
        <div class="filter-group">
            <label for="from">From Date</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">To Date</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <div class="filter-group" style="flex: 1; min-inline-size: 200px;">
            <label for="search">Search Sale # or Product</label>
            <input type="text" id="search" name="search" placeholder="SAL-... or product name/SKU" value="<c:out value='${search}'/>">
        </div>
        <button type="submit" class="btn btn-primary">Filter</button>
    </form>

    <div tabindex="0" role="region" aria-label="Sales History Table" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">Sale Number</th>
                <th scope="col">Sale Date</th>
                <th scope="col" class="num">Line Items</th>
                <th scope="col" class="num">Total Amount</th>
                <th scope="col">Status</th>
                <th scope="col">Recorded By</th>
                <th scope="col">Action</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty sales}">
                    <tr><td colspan="7" class="empty-state">No sales found in this period.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="s" items="${sales}">
                        <tr>
                            <td><strong><c:out value="${s.saleNumber}"/></strong></td>
                            <td><c:out value="${s.formattedSaleDate}"/></td>
                            <td class="num"><c:out value="${s.itemCount}"/></td>
                            <td class="num"><strong>&#8377;<fmt:formatNumber value="${s.totalAmount}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                            <td><span class="badge badge-success"><c:out value="${s.status}"/></span></td>
                            <td><c:out value="${s.createdByName}"/></td>
                            <td>
                                <a href="${pageContext.request.contextPath}/sales/detail?id=${s.id}" class="btn btn-secondary btn-sm">View Detail</a>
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
