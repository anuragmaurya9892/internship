<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Supplier Price Comparison"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Supplier Price Comparison</h1>
        <p class="page-subtitle">Compare historical and latest recorded unit costs for the same product across suppliers (FR-24).</p>
    </div>
    <a href="${pageContext.request.contextPath}/suppliers" class="btn btn-secondary">&larr; Back to Suppliers</a>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/suppliers/prices" class="filter-bar">
        <div class="filter-group" style="min-inline-size: 280px;">
            <label for="productId">Filter by Product</label>
            <select id="productId" name="productId">
                <option value="">All Products</option>
                <c:forEach var="p" items="${products}">
                    <option value="${p.id}" <c:if test="${selectedProductId == p.id}">selected</c:if>>
                        <c:out value="${p.name}"/> (<c:out value="${p.sku}"/>)
                    </option>
                </c:forEach>
            </select>
        </div>
        <button type="submit" class="btn btn-primary">Filter</button>
    </form>

    <div tabindex="0" role="region" aria-label="Supplier Price Comparison Table" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">Product</th>
                <th scope="col">Supplier</th>
                <th scope="col" class="num">Latest Unit Cost</th>
                <th scope="col" class="num">Min Cost</th>
                <th scope="col" class="num">Avg Cost</th>
                <th scope="col" class="num">Max Cost</th>
                <th scope="col" class="num">Orders</th>
                <th scope="col">Last Purchase</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty comparisons}">
                    <tr><td colspan="8" class="empty-state">No non-cancelled purchase price records found yet.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="cRow" items="${comparisons}">
                        <tr>
                            <td><strong><c:out value="${cRow.productName}"/></strong> <small style="color: var(--text-subtle);">(<c:out value="${cRow.productSku}"/>)</small></td>
                            <td><c:out value="${cRow.supplierName}"/></td>
                            <td class="num"><strong>&#8377;<fmt:formatNumber value="${cRow.latestUnitCost}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${cRow.minUnitCost}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${cRow.avgUnitCost}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${cRow.maxUnitCost}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num"><c:out value="${cRow.purchaseCount}"/></td>
                            <td><c:out value="${cRow.formattedLastPurchaseDate}"/></td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
