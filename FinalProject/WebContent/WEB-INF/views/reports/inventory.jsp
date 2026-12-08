<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Inventory Report"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Inventory Valuation &amp; Movement Report</h1>
        <p class="page-subtitle">Stock valuation, low-stock flags, movement velocity, and coverage estimates for <c:out value="${fromDate}"/> to <c:out value="${toDate}"/>.</p>
    </div>
    <a href="${pageContext.request.contextPath}/reports/export?type=inventory&amp;from=${fromDate}&amp;to=${toDate}" class="btn btn-primary">Export CSV</a>
</div>

<%@ include file="/WEB-INF/views/reports/tabs.jspf" %>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/reports/inventory" class="filter-bar" style="margin-block-end: 0;">
        <div class="filter-group">
            <label for="from">Lookback From</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">Lookback To</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <button type="submit" class="btn btn-primary">Update Lookback</button>
    </form>
</div>

<section class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Active Stock Value (Cost)</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${totalCostValue}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card kpi-success">
        <div class="kpi-label">Active Stock Value (Retail)</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${totalSellValue}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card kpi-danger">
        <div class="kpi-label">Low / Out-of-Stock SKUs</div>
        <div class="kpi-value"><c:out value="${lowStockCount}"/></div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Slow / No-Sales SKUs</div>
        <div class="kpi-value"><c:out value="${slowCount}"/></div>
        <div class="kpi-meta">Over selected lookback period</div>
    </div>
</section>

<div class="card">
    <div tabindex="0" role="region" aria-label="Inventory Report Table" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">SKU</th>
                <th scope="col">Product</th>
                <th scope="col" class="num">Stock</th>
                <th scope="col" class="num">Min</th>
                <th scope="col" class="num">Value (Cost)</th>
                <th scope="col" class="num">Sold (Period)</th>
                <th scope="col" class="num">Est. Coverage</th>
                <th scope="col">Movement</th>
                <th scope="col">Status</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="r" items="${inventoryRows}">
                <tr>
                    <td><code><c:out value="${r.product.sku}"/></code></td>
                    <td><strong><c:out value="${r.product.name}"/></strong></td>
                    <td class="num"><strong><c:out value="${r.product.stockQuantity}"/></strong></td>
                    <td class="num"><c:out value="${r.product.minimumStock}"/></td>
                    <td class="num">&#8377;<fmt:formatNumber value="${r.product.stockValueCost}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td class="num"><c:out value="${r.unitsSoldLookback}"/></td>
                    <td class="num">
                        <c:choose>
                            <c:when test="${not empty r.coverageDays}">~<c:out value="${r.coverageDays}"/> days</c:when>
                            <c:otherwise><span style="color: var(--text-subtle);">—</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <span class="badge ${r.movementStatus eq 'FAST' ? 'badge-success' : (r.movementStatus eq 'NO_SALES' ? 'badge-warning' : 'badge-neutral')}">
                            <c:out value="${r.movementStatus}"/>
                        </span>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${not r.product.active}"><span class="badge badge-neutral">Inactive</span></c:when>
                            <c:when test="${r.product.stockQuantity == 0}"><span class="badge badge-danger">Out of Stock</span></c:when>
                            <c:when test="${r.product.lowStock}"><span class="badge badge-warning">Low Stock</span></c:when>
                            <c:otherwise><span class="badge badge-success">Healthy</span></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
