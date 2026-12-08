<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Sale ${sale.saleNumber}"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Sale <c:out value="${sale.saleNumber}"/></h1>
        <p class="page-subtitle">Recorded on <c:out value="${sale.formattedSaleDate}"/> by <c:out value="${sale.createdByName}"/></p>
    </div>
    <div class="page-actions">
        <a href="${pageContext.request.contextPath}/sales/new" class="btn btn-primary">+ Record Another Sale</a>
        <a href="${pageContext.request.contextPath}/sales" class="btn btn-secondary">&larr; Back to Sales</a>
    </div>
</div>

<section class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Sale Total</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${sale.totalAmount}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Cost Snapshot (COGS)</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${sale.totalCost}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card kpi-success">
        <div class="kpi-label">Est. Gross Profit</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${sale.estimatedGrossProfit}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card kpi-info">
        <div class="kpi-label">Status</div>
        <div class="kpi-value"><span class="badge badge-success" style="font-size: 0.9rem;"><c:out value="${sale.status}"/></span></div>
    </div>
</section>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Line Items</h2>
    </div>
    <div tabindex="0" role="region" aria-label="Sale Line Items" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">SKU</th>
                <th scope="col">Product</th>
                <th scope="col" class="num">Qty</th>
                <th scope="col" class="num">Unit Selling Price</th>
                <th scope="col" class="num">Unit Cost Snapshot</th>
                <th scope="col" class="num">Line Total</th>
                <th scope="col" class="num">Est. Gross Profit</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="item" items="${sale.items}">
                <tr>
                    <td><code><c:out value="${item.productSku}"/></code></td>
                    <td><strong><c:out value="${item.productName}"/></strong></td>
                    <td class="num"><c:out value="${item.quantity}"/></td>
                    <td class="num">&#8377;<fmt:formatNumber value="${item.unitPrice}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td class="num">&#8377;<fmt:formatNumber value="${item.unitCostSnapshot}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td class="num"><strong>&#8377;<fmt:formatNumber value="${item.lineTotal}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                    <td class="num" style="color: var(--success);">&#8377;<fmt:formatNumber value="${item.lineGrossProfit}" minFractionDigits="2" maxFractionDigits="2"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
