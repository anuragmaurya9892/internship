<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Purchase ${purchase.purchaseNumber}"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Purchase <c:out value="${purchase.purchaseNumber}"/></h1>
        <p class="page-subtitle">
            Supplier: <strong><c:out value="${purchase.supplierName}"/></strong> &bull;
            Created: <c:out value="${purchase.formattedPurchaseDate}"/>
            <c:if test="${not empty purchase.receivedAt}">
                &bull; Received: <strong><c:out value="${purchase.formattedReceivedAt}"/></strong>
            </c:if>
        </p>
    </div>
    <div class="page-actions">
        <c:if test="${purchase.status eq 'DRAFT'}">
            <form method="post" action="${pageContext.request.contextPath}/purchases/receive" class="inline-form">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="id" value="${purchase.id}">
                <button type="submit" class="btn btn-success"
                        data-confirm="Mark ${purchase.purchaseNumber} as RECEIVED? Inventory quantities will be incremented in one transaction.">
                    Receive Goods &amp; Update Stock
                </button>
            </form>
            <form method="post" action="${pageContext.request.contextPath}/purchases/cancel" class="inline-form">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="id" value="${purchase.id}">
                <button type="submit" class="btn btn-danger" data-confirm="Cancel this draft purchase order?">Cancel Draft</button>
            </form>
        </c:if>
        <a href="${pageContext.request.contextPath}/purchases" class="btn btn-secondary">&larr; Back to Purchases</a>
    </div>
</div>

<section class="kpi-grid">
    <div class="kpi-card">
        <div class="kpi-label">Order Total</div>
        <div class="kpi-value">&#8377;<fmt:formatNumber value="${purchase.totalAmount}" minFractionDigits="2" maxFractionDigits="2"/></div>
    </div>
    <div class="kpi-card kpi-info">
        <div class="kpi-label">Status</div>
        <div class="kpi-value">
            <span class="badge ${purchase.status eq 'RECEIVED' ? 'badge-success' : (purchase.status eq 'DRAFT' ? 'badge-warning' : 'badge-neutral')}" style="font-size: 0.9rem;">
                <c:out value="${purchase.status}"/>
            </span>
        </div>
    </div>
    <div class="kpi-card">
        <div class="kpi-label">Line Items</div>
        <div class="kpi-value"><c:out value="${purchase.itemCount}"/></div>
    </div>
</section>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Ordered Items</h2>
    </div>
    <div tabindex="0" role="region" aria-label="Purchase Order Line Items" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">SKU</th>
                <th scope="col">Product</th>
                <th scope="col" class="num">Quantity</th>
                <th scope="col" class="num">Unit Cost</th>
                <th scope="col" class="num">Line Total</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="item" items="${purchase.items}">
                <tr>
                    <td><code><c:out value="${item.productSku}"/></code></td>
                    <td><strong><c:out value="${item.productName}"/></strong></td>
                    <td class="num"><c:out value="${item.quantity}"/></td>
                    <td class="num">&#8377;<fmt:formatNumber value="${item.unitCost}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td class="num"><strong>&#8377;<fmt:formatNumber value="${item.lineTotal}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
