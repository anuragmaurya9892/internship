<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Stock Movements"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Stock Movement Audit Trail</h1>
        <p class="page-subtitle">
            <c:choose>
                <c:when test="${not empty selectedProduct}">
                    Showing movements for <strong><c:out value="${selectedProduct.name}"/></strong> (<code><c:out value="${selectedProduct.sku}"/></code>) &mdash; Current stock: <strong><c:out value="${selectedProduct.stockQuantity}"/></strong>
                </c:when>
                <c:otherwise>Every opening balance, purchase receipt, and sale stock change recorded in your business.</c:otherwise>
            </c:choose>
        </p>
    </div>
    <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary">&larr; Back to Inventory</a>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/products/movements" class="filter-bar">
        <div class="filter-group" style="min-inline-size: 280px;">
            <label for="productId">Filter by Product</label>
            <select id="productId" name="productId">
                <option value="">All Products (Recent 150)</option>
                <c:forEach var="p" items="${products}">
                    <option value="${p.id}" <c:if test="${not empty selectedProduct and selectedProduct.id == p.id}">selected</c:if>>
                        <c:out value="${p.name}"/> (<c:out value="${p.sku}"/>)
                    </option>
                </c:forEach>
            </select>
        </div>
        <button type="submit" class="btn btn-primary">Filter</button>
    </form>

    <div tabindex="0" role="region" aria-label="Stock Movement History" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">Date &amp; Time</th>
                <th scope="col">Product</th>
                <th scope="col">Type</th>
                <th scope="col" class="num">Qty Change</th>
                <th scope="col">Reference</th>
                <th scope="col">Note</th>
                <th scope="col">Recorded By</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty movements}">
                    <tr><td colspan="7" class="empty-state">No stock movements recorded yet.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="m" items="${movements}">
                        <tr>
                            <td><c:out value="${m.formattedCreatedAt}"/></td>
                            <td><c:out value="${m.productName}"/> <small style="color: var(--text-subtle);">(<c:out value="${m.productSku}"/>)</small></td>
                            <td>
                                <span class="badge ${m.quantityChange gt 0 ? 'badge-success' : 'badge-warning'}">
                                    <c:out value="${m.movementType}"/>
                                </span>
                            </td>
                            <td class="num" style="font-weight: 700; color: ${m.quantityChange gt 0 ? 'var(--success)' : 'var(--danger)'};">
                                <c:out value="${m.quantityChange gt 0 ? '+' : ''}"/><c:out value="${m.quantityChange}"/>
                            </td>
                            <td><c:out value="${m.referenceType}"/> <c:if test="${not empty m.referenceId}">#<c:out value="${m.referenceId}"/></c:if></td>
                            <td><c:out value="${m.note}"/></td>
                            <td><c:out value="${m.createdByName}"/></td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
