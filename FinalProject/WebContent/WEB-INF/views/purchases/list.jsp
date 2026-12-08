<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Purchases"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Purchase Orders</h1>
        <p class="page-subtitle">Orders start in <strong>DRAFT</strong>. Inventory increases strictly once when marked <strong>RECEIVED</strong>.</p>
    </div>
    <div class="page-actions">
        <a href="${pageContext.request.contextPath}/suppliers/prices" class="btn btn-secondary">Supplier Prices</a>
        <a href="${pageContext.request.contextPath}/purchases/new" class="btn btn-primary">+ Create Draft Purchase</a>
    </div>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/purchases" class="filter-bar">
        <div class="filter-group">
            <label for="from">From</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">To</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <div class="filter-group">
            <label for="status">Status</label>
            <select id="status" name="status">
                <option value="ALL" <c:if test="${status eq 'ALL'}">selected</c:if>>All Statuses</option>
                <option value="DRAFT" <c:if test="${status eq 'DRAFT'}">selected</c:if>>DRAFT</option>
                <option value="RECEIVED" <c:if test="${status eq 'RECEIVED'}">selected</c:if>>RECEIVED</option>
                <option value="CANCELLED" <c:if test="${status eq 'CANCELLED'}">selected</c:if>>CANCELLED</option>
            </select>
        </div>
        <div class="filter-group">
            <label for="supplierId">Supplier</label>
            <select id="supplierId" name="supplierId">
                <option value="">All Suppliers</option>
                <c:forEach var="sup" items="${suppliers}">
                    <option value="${sup.id}" <c:if test="${supplierId == sup.id}">selected</c:if>><c:out value="${sup.name}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="filter-group" style="flex: 1;">
            <label for="search">Search PO #</label>
            <input type="text" id="search" name="search" value="<c:out value='${search}'/>" placeholder="PUR-...">
        </div>
        <button type="submit" class="btn btn-primary">Filter</button>
    </form>

    <div tabindex="0" role="region" aria-label="Purchase Orders Table" class="table-wrapper">
        <table>
            <thead>
            <tr>
                <th scope="col">Purchase #</th>
                <th scope="col">Date</th>
                <th scope="col">Supplier</th>
                <th scope="col" class="num">Items</th>
                <th scope="col" class="num">Total Amount</th>
                <th scope="col">Status</th>
                <th scope="col">Actions</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty purchases}">
                    <tr><td colspan="7" class="empty-state">No purchases found for the selected filters.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="po" items="${purchases}">
                        <tr>
                            <td><strong><c:out value="${po.purchaseNumber}"/></strong></td>
                            <td><c:out value="${po.formattedPurchaseDate}"/></td>
                            <td><c:out value="${po.supplierName}"/></td>
                            <td class="num"><c:out value="${po.itemCount}"/></td>
                            <td class="num"><strong>&#8377;<fmt:formatNumber value="${po.totalAmount}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                            <td>
                                <span class="badge ${po.status eq 'RECEIVED' ? 'badge-success' : (po.status eq 'DRAFT' ? 'badge-warning' : 'badge-neutral')}">
                                    <c:out value="${po.status}"/>
                                </span>
                            </td>
                            <td>
                                <div class="actions-cell">
                                    <a href="${pageContext.request.contextPath}/purchases/detail?id=${po.id}" class="btn btn-secondary btn-sm">Detail</a>
                                    <c:if test="${po.status eq 'DRAFT'}">
                                        <form method="post" action="${pageContext.request.contextPath}/purchases/receive" class="inline-form">
                                            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                            <input type="hidden" name="id" value="${po.id}">
                                            <button type="submit" class="btn btn-success btn-sm"
                                                    data-confirm="Confirm receipt of ${po.purchaseNumber}? Product stock will increase immediately and cannot be reversed.">
                                                Receive
                                            </button>
                                        </form>
                                        <form method="post" action="${pageContext.request.contextPath}/purchases/cancel" class="inline-form">
                                            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                            <input type="hidden" name="id" value="${po.id}">
                                            <button type="submit" class="btn btn-danger btn-sm"
                                                    data-confirm="Cancel draft purchase ${po.purchaseNumber}?">
                                                Cancel
                                            </button>
                                        </form>
                                    </c:if>
                                </div>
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
