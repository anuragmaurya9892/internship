<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Estimated Profit Report"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Estimated Profit Report</h1>
        <p class="page-subtitle">Operational profitability summary from <c:out value="${fromDate}"/> to <c:out value="${toDate}"/>.</p>
    </div>
    <a href="${pageContext.request.contextPath}/reports/export?type=profit&amp;from=${fromDate}&amp;to=${toDate}" class="btn btn-primary">Export CSV</a>
</div>

<%@ include file="/WEB-INF/views/reports/tabs.jspf" %>

<div class="alert alert-info" role="note">
    <strong>Operational Estimate Notice:</strong> Profit figures are operational estimates computed from completed sales revenue, historical <code>unit_cost_snapshot</code> COGS, and recorded operating expenses. They exclude tax/GST, returns, discounts, shipping, and audited accounting adjustments.
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/reports/profit" class="filter-bar" style="margin-block-end: 0;">
        <div class="filter-group">
            <label for="from">From Date</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">To Date</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <button type="submit" class="btn btn-primary">Recalculate</button>
    </form>
</div>

<section class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Sales Revenue</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${profit.salesRevenue}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta"><c:out value="${profit.completedSalesCount}"/> completed sales</div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Cost of Goods Sold (COGS)</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${profit.costOfGoodsSold}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta">Using historical unit cost snapshot</div>
    </div>
    <div class="kpi-card kpi-success">
        <div class="kpi-label">Estimated Gross Profit</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${profit.grossProfit}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta">Gross Margin: <c:out value="${profit.grossMarginPercent}"/>%</div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Recorded Operating Expenses</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${profit.operatingExpenses}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card ${profit.estimatedOperatingProfit lt 0 ? 'kpi-danger' : 'kpi-success'}">
        <div class="kpi-label">Est. Operating Profit</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${profit.estimatedOperatingProfit}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta">Operating Margin: <c:out value="${profit.operatingMarginPercent}"/>%</div>
    </div>
</section>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Gross Profit Contribution by Product</h2>
    </div>
    <div tabindex="0" role="region" aria-label="Product Profit Breakdown" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">SKU</th>
                <th scope="col">Product</th>
                <th scope="col" class="num">Units Sold</th>
                <th scope="col" class="num">Sales Revenue</th>
                <th scope="col" class="num">COGS</th>
                <th scope="col" class="num">Est. Gross Profit</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty profit.productProfits}">
                    <tr><td colspan="6" class="empty-state">No completed product sales in this period.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="pp" items="${profit.productProfits}">
                        <tr>
                            <td><code><c:out value="${pp.sku}"/></code></td>
                            <td><strong><c:out value="${pp.productName}"/></strong></td>
                            <td class="num"><c:out value="${pp.unitsSold}"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${pp.revenue}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${pp.cogs}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num" style="color: var(--success);"><strong>&#8377;<fmt:formatNumber value="${pp.grossProfit}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
