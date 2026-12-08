<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Dashboard"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Operations Dashboard</h1>
        <p class="page-subtitle">Period: <strong><c:out value="${fromDate}"/></strong> to <strong><c:out value="${toDate}"/></strong></p>
    </div>
    <div class="page-actions">
        <a href="${pageContext.request.contextPath}/sales/new" class="btn btn-primary">+ Record Sale</a>
        <a href="${pageContext.request.contextPath}/purchases/new" class="btn btn-secondary">+ Draft Purchase</a>
        <a href="${pageContext.request.contextPath}/products/new" class="btn btn-secondary">+ Add Product</a>
    </div>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/dashboard" class="filter-bar" style="margin-block-end: 0;">
        <div class="filter-group">
            <label for="from">From Date</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">To Date</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <button type="submit" class="btn btn-primary">Apply Range</button>
        <a href="${pageContext.request.contextPath}/dashboard?preset=7d" class="btn btn-secondary btn-sm">Last 7 Days</a>
        <a href="${pageContext.request.contextPath}/dashboard?preset=30d" class="btn btn-secondary btn-sm">Last 30 Days</a>
        <a href="${pageContext.request.contextPath}/dashboard?preset=month" class="btn btn-secondary btn-sm">This Month</a>
        <a href="${pageContext.request.contextPath}/dashboard?preset=90d" class="btn btn-secondary btn-sm">Last 90 Days</a>
    </form>
</div>

<section class="kpi-grid" aria-label="Key Performance Metrics">
    <div class="kpi-card">
        <div class="kpi-label">Sales Revenue</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${summary.salesRevenue}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta"><c:out value="${summary.salesCount}"/> completed sale(s)</div>
    </div>
    <div class="kpi-card kpi-success">
        <div class="kpi-label">Est. Gross Profit</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${summary.grossProfit}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta">COGS: &#8377;<fmt:formatNumber value="${summary.costOfGoodsSold}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card ${summary.estimatedOperatingProfit lt 0 ? 'kpi-danger' : 'kpi-success'}">
        <div class="kpi-label">Est. Operating Profit</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${summary.estimatedOperatingProfit}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta">Gross profit minus expenses</div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Recorded Expenses</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${summary.operatingExpenses}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta"><a href="${pageContext.request.contextPath}/expenses">View expenses &rarr;</a></div>
    </div>
    <div class="kpi-card kpi-info">
        <div class="kpi-label">Received Purchases</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${summary.receivedPurchasesTotal}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="kpi-meta"><c:out value="${summary.draftPurchaseCount}"/> draft PO(s) pending</div>
    </div>
    <div class="kpi-card ${summary.lowStockCount gt 0 ? 'kpi-danger' : ''}">
        <div class="kpi-label">Active Products / Low Stock</div>
        <div class="kpi-value"><c:out value="${summary.activeProductCount}"/> <span style="font-size: 1rem; color: var(--danger);">/ <c:out value="${summary.lowStockCount}"/> low</span></div>
        <div class="kpi-meta"><c:out value="${summary.outOfStockCount}"/> out of stock</div>
    </div>
</section>

<div class="grid-2">
    <section class="card" aria-labelledby="monthly-sales-heading">
        <div class="card-header">
            <h2 id="monthly-sales-heading" class="card-title">Monthly Sales Summary (Last 6 Months)</h2>
            <a href="${pageContext.request.contextPath}/reports/sales?groupBy=MONTHLY" class="btn btn-secondary btn-sm">Full Report</a>
        </div>
        <div class="bar-chart-vertical" role="list" aria-label="Monthly sales revenue bars">
            <c:forEach var="pt" items="${summary.monthlySales}">
                <div class="bar-col" role="listitem">
                    <span class="bar-val">&#8377;<fmt:formatNumber value="${pt.revenue}" maxFractionDigits="0"/></span>
                    <div class="bar-track" title="${pt.label}: INR ${pt.revenue} (${pt.saleCount} sales)">
                        <div class="bar-fill" style="block-size: ${pt.barPercent}%;"></div>
                    </div>
                    <span class="bar-lbl"><c:out value="${pt.label}"/></span>
                </div>
            </c:forEach>
        </div>
    </section>

    <section class="card" aria-labelledby="insights-preview-heading">
        <div class="card-header">
            <h2 id="insights-preview-heading" class="card-title">Rule-Based Operational Insights</h2>
            <a href="${pageContext.request.contextPath}/insights" class="btn btn-secondary btn-sm">View All</a>
        </div>
        <c:choose>
            <c:when test="${empty summary.insights}">
                <p class="empty-state">No urgent operational alerts right now. Everything looks healthy.</p>
            </c:when>
            <c:otherwise>
                <div class="insight-list">
                    <c:forEach var="ins" items="${summary.insights}">
                        <div class="insight-card severity-${ins.severity}">
                            <div class="insight-top">
                                <span class="badge ${ins.severity eq 'CRITICAL' ? 'badge-danger' : (ins.severity eq 'WARNING' ? 'badge-warning' : 'badge-info')}">
                                    <c:out value="${ins.severity}"/> &bull; <c:out value="${ins.category}"/>
                                </span>
                                <a href="${pageContext.request.contextPath}${ins.actionPath}" class="btn btn-secondary btn-sm">
                                    <c:out value="${ins.actionLabel}"/>
                                </a>
                            </div>
                            <h3 class="insight-title"><c:out value="${ins.title}"/></h3>
                            <p class="insight-explain"><c:out value="${ins.explanation}"/></p>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<div class="grid-2">
    <section class="card" aria-labelledby="low-stock-heading">
        <div class="card-header">
            <h2 id="low-stock-heading" class="card-title">Low-Stock Alerts</h2>
            <a href="${pageContext.request.contextPath}/products?lowStock=true" class="btn btn-secondary btn-sm">View All Low Stock</a>
        </div>
        <c:choose>
            <c:when test="${empty summary.lowStockProducts}">
                <p class="empty-state">All active products are above their minimum stock threshold.</p>
            </c:when>
            <c:otherwise>
                <div tabindex="0" role="region" aria-labelledby="low-stock-heading" class="table-wrapper">
                    <table>
                        <thead>
                        <tr>
                            <th scope="col">Product</th>
                            <th scope="col">SKU</th>
                            <th scope="col" class="num">In Stock</th>
                            <th scope="col" class="num">Min Stock</th>
                            <th scope="col">Status</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="p" items="${summary.lowStockProducts}">
                            <tr>
                                <td><a href="${pageContext.request.contextPath}/products/edit?id=${p.id}"><c:out value="${p.name}"/></a></td>
                                <td><code><c:out value="${p.sku}"/></code></td>
                                <td class="num"><strong><c:out value="${p.stockQuantity}"/></strong></td>
                                <td class="num"><c:out value="${p.minimumStock}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${p.stockQuantity == 0}">
                                            <span class="badge badge-danger">Out of Stock</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge badge-warning">Low Stock</span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="card" aria-labelledby="best-sellers-heading">
        <div class="card-header">
            <h2 id="best-sellers-heading" class="card-title">Best-Selling Products (Selected Period)</h2>
            <a href="${pageContext.request.contextPath}/reports/sales" class="btn btn-secondary btn-sm">Sales Report</a>
        </div>
        <c:choose>
            <c:when test="${empty summary.bestSellers}">
                <p class="empty-state">No product sales recorded in the selected date range.</p>
            </c:when>
            <c:otherwise>
                <div tabindex="0" role="region" aria-labelledby="best-sellers-heading" class="table-wrapper">
                    <table>
                        <thead>
                        <tr>
                            <th scope="col">Product</th>
                            <th scope="col" class="num">Units Sold</th>
                            <th scope="col" class="num">Revenue</th>
                            <th scope="col" class="num">Gross Profit</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="bs" items="${summary.bestSellers}">
                            <tr>
                                <td><c:out value="${bs.productName}"/> <small style="color: var(--text-subtle);">(<c:out value="${bs.sku}"/>)</small></td>
                                <td class="num"><strong><c:out value="${bs.unitsSold}"/></strong></td>
                                <td class="num">&#8377;<fmt:formatNumber value="${bs.revenue}" minFractionDigits="2" maxFractionDigits="2"/></td>
                                <td class="num">&#8377;<fmt:formatNumber value="${bs.grossProfit}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<div class="grid-2">
    <section class="card" aria-labelledby="recent-sales-heading">
        <div class="card-header">
            <h2 id="recent-sales-heading" class="card-title">Recent Sales</h2>
            <a href="${pageContext.request.contextPath}/sales" class="btn btn-secondary btn-sm">All Sales</a>
        </div>
        <c:choose>
            <c:when test="${empty summary.recentSales}">
                <p class="empty-state">No sales recorded yet.</p>
            </c:when>
            <c:otherwise>
                <div tabindex="0" role="region" aria-labelledby="recent-sales-heading" class="table-wrapper">
                    <table>
                        <thead>
                        <tr>
                            <th scope="col">Sale #</th>
                            <th scope="col">Date</th>
                            <th scope="col" class="num">Items</th>
                            <th scope="col" class="num">Total</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="s" items="${summary.recentSales}">
                            <tr>
                                <td><a href="${pageContext.request.contextPath}/sales/detail?id=${s.id}"><strong><c:out value="${s.saleNumber}"/></strong></a></td>
                                <td><c:out value="${s.formattedSaleDate}"/></td>
                                <td class="num"><c:out value="${s.itemCount}"/></td>
                                <td class="num">&#8377;<fmt:formatNumber value="${s.totalAmount}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="card" aria-labelledby="recent-purchases-heading">
        <div class="card-header">
            <h2 id="recent-purchases-heading" class="card-title">Recent Purchases</h2>
            <a href="${pageContext.request.contextPath}/purchases" class="btn btn-secondary btn-sm">All Purchases</a>
        </div>
        <c:choose>
            <c:when test="${empty summary.recentPurchases}">
                <p class="empty-state">No purchases recorded yet.</p>
            </c:when>
            <c:otherwise>
                <div tabindex="0" role="region" aria-labelledby="recent-purchases-heading" class="table-wrapper">
                    <table>
                        <thead>
                        <tr>
                            <th scope="col">Purchase #</th>
                            <th scope="col">Supplier</th>
                            <th scope="col">Status</th>
                            <th scope="col" class="num">Total</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="po" items="${summary.recentPurchases}">
                            <tr>
                                <td><a href="${pageContext.request.contextPath}/purchases/detail?id=${po.id}"><strong><c:out value="${po.purchaseNumber}"/></strong></a></td>
                                <td><c:out value="${po.supplierName}"/></td>
                                <td>
                                    <span class="badge ${po.status eq 'RECEIVED' ? 'badge-success' : (po.status eq 'DRAFT' ? 'badge-warning' : 'badge-neutral')}">
                                        <c:out value="${po.status}"/>
                                    </span>
                                </td>
                                <td class="num">&#8377;<fmt:formatNumber value="${po.totalAmount}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
