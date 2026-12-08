<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Sales Report"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Sales Report</h1>
        <p class="page-subtitle">Daily, weekly, and monthly sales revenue, COGS, and product rankings.</p>
    </div>
    <a href="${pageContext.request.contextPath}/reports/export?type=sales&amp;from=${fromDate}&amp;to=${toDate}&amp;groupBy=${groupBy}" class="btn btn-primary">Export CSV</a>
</div>

<%@ include file="/WEB-INF/views/reports/tabs.jspf" %>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/reports/sales" class="filter-bar" style="margin-block-end: 0;">
        <div class="filter-group">
            <label for="from">From Date</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">To Date</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <div class="filter-group">
            <label for="groupBy">Grouping</label>
            <select id="groupBy" name="groupBy">
                <option value="DAILY" <c:if test="${groupBy eq 'DAILY'}">selected</c:if>>Daily</option>
                <option value="WEEKLY" <c:if test="${groupBy eq 'WEEKLY'}">selected</c:if>>Weekly</option>
                <option value="MONTHLY" <c:if test="${groupBy eq 'MONTHLY'}">selected</c:if>>Monthly</option>
            </select>
        </div>
        <button type="submit" class="btn btn-primary">Run Report</button>
    </form>
</div>

<section class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Total Sales Revenue</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${totalRevenue}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta"><c:out value="${totalSalesCount}"/> completed sale(s)</div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Cost of Goods Sold</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${totalCogs}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta"><c:out value="${totalUnitsSold}"/> units sold</div>
    </div>
    <div class="kpi-card kpi-success">
        <div class="kpi-label">Est. Gross Profit</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${totalGrossProfit}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
</section>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Sales by Period (<c:out value="${groupBy}"/>)</h2>
    </div>
    <div tabindex="0" role="region" aria-label="Sales Summary by Period" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">Period</th>
                <th scope="col" class="num">Sales Count</th>
                <th scope="col" class="num">Units Sold</th>
                <th scope="col" class="num">Revenue</th>
                <th scope="col" class="num">COGS</th>
                <th scope="col" class="num">Gross Profit</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty periods}">
                    <tr><td colspan="6" class="empty-state">No completed sales recorded in the selected date range.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="row" items="${periods}">
                        <tr>
                            <td><strong><c:out value="${row.periodLabel}"/></strong></td>
                            <td class="num"><c:out value="${row.saleCount}"/></td>
                            <td class="num"><c:out value="${row.unitsSold}"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${row.revenue}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${row.cogs}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num" style="color: var(--success);"><strong>&#8377;<fmt:formatNumber value="${row.grossProfit}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Product Sales Ranking (Best Sellers &rarr; Slow Movers)</h2>
    </div>
    <div tabindex="0" role="region" aria-label="Product Sales Ranking" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">SKU</th>
                <th scope="col">Product</th>
                <th scope="col" class="num">Units Sold</th>
                <th scope="col" class="num">Revenue</th>
                <th scope="col" class="num">Gross Profit</th>
                <th scope="col" class="num">Current Stock</th>
                <th scope="col" class="num">Est. Stock Coverage</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="pp" items="${productPerformance}">
                <tr>
                    <td><code><c:out value="${pp.sku}"/></code></td>
                    <td><strong><c:out value="${pp.productName}"/></strong></td>
                    <td class="num"><strong><c:out value="${pp.unitsSold}"/></strong></td>
                    <td class="num">&#8377;<fmt:formatNumber value="${pp.revenue}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td class="num">&#8377;<fmt:formatNumber value="${pp.grossProfit}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td class="num"><c:out value="${pp.currentStock}"/></td>
                    <td class="num">
                        <c:choose>
                            <c:when test="${not empty pp.stockCoverageDays}">
                                ~<c:out value="${pp.stockCoverageDays}"/> days
                            </c:when>
                            <c:otherwise>
                                <span style="color: var(--text-subtle);">Insufficient history</span>
                            </c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
