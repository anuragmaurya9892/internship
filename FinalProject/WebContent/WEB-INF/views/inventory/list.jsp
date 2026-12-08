<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Inventory"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Product Inventory</h1>
        <p class="page-subtitle">Manage SKUs, stock thresholds, categories, and movement logs.</p>
    </div>
    <div class="page-actions">
        <a href="${pageContext.request.contextPath}/products/movements" class="btn btn-secondary">Stock Movements</a>
        <a href="${pageContext.request.contextPath}/products/new" class="btn btn-primary">+ Add Product</a>
    </div>
</div>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/products" class="filter-bar">
        <div class="filter-group" style="flex: 1; min-inline-size: 200px;">
            <label for="search">Search Name or SKU</label>
            <input type="text" id="search" name="search" placeholder="Search product name, SKU..." value="<c:out value='${search}'/>">
        </div>
        <div class="filter-group">
            <label for="categoryId">Category</label>
            <select id="categoryId" name="categoryId">
                <option value="">All Categories</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.id}" <c:if test="${categoryId == cat.id}">selected</c:if>><c:out value="${cat.name}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="filter-group">
            <label for="status">Status</label>
            <select id="status" name="status">
                <option value="ACTIVE" <c:if test="${status eq 'ACTIVE'}">selected</c:if>>Active Only</option>
                <option value="INACTIVE" <c:if test="${status eq 'INACTIVE'}">selected</c:if>>Inactive Only</option>
                <option value="ALL" <c:if test="${status eq 'ALL'}">selected</c:if>>All</option>
            </select>
        </div>
        <div class="filter-group">
            <label for="sortBy">Sort By</label>
            <select id="sortBy" name="sortBy">
                <option value="name" <c:if test="${sortBy eq 'name'}">selected</c:if>>Name</option>
                <option value="sku" <c:if test="${sortBy eq 'sku'}">selected</c:if>>SKU</option>
                <option value="stock" <c:if test="${sortBy eq 'stock'}">selected</c:if>>Stock Quantity</option>
                <option value="selling_price" <c:if test="${sortBy eq 'selling_price'}">selected</c:if>>Selling Price</option>
            </select>
        </div>
        <div class="filter-group" style="min-inline-size: auto;">
            <label style="display: flex; align-items: center; gap: 0.4rem; padding-block-end: 0.4rem;">
                <input type="checkbox" name="lowStock" value="true" style="inline-size: auto;" <c:if test="${lowStock}">checked</c:if>>
                Low Stock Only
            </label>
        </div>
        <button type="submit" class="btn btn-primary">Filter</button>
        <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary">Reset</a>
    </form>

    <div tabindex="0" role="region" aria-label="Product Inventory Table" class="table-wrapper">
        <table>
            <caption>Showing <c:out value="${products.size()}"/> of <c:out value="${totalItems}"/> matching product(s)</caption>
            <thead>
            <tr>
                <th scope="col">SKU</th>
                <th scope="col">Product Name</th>
                <th scope="col">Category</th>
                <th scope="col" class="num">Purchase Price</th>
                <th scope="col" class="num">Selling Price</th>
                <th scope="col" class="num">Stock</th>
                <th scope="col" class="num">Min Stock</th>
                <th scope="col">Status</th>
                <th scope="col">Actions</th>
            </tr>
            </thead>
            <tbody>
            <c:choose>
                <c:when test="${empty products}">
                    <tr><td colspan="9" class="empty-state">No products found matching your criteria.</td></tr>
                </c:when>
                <c:otherwise>
                    <c:forEach var="p" items="${products}">
                        <tr>
                            <td><code><c:out value="${p.sku}"/></code></td>
                            <td>
                                <strong><c:out value="${p.name}"/></strong>
                                <c:if test="${not empty p.description}">
                                    <div style="font-size: 0.78rem; color: var(--text-subtle);"><c:out value="${p.description}"/></div>
                                </c:if>
                            </td>
                            <td><c:out value="${empty p.categoryName ? 'Uncategorized' : p.categoryName}"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${p.purchasePrice}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num">&#8377;<fmt:formatNumber value="${p.sellingPrice}" minFractionDigits="2" maxFractionDigits="2"/></td>
                            <td class="num"><strong><c:out value="${p.stockQuantity}"/></strong></td>
                            <td class="num"><c:out value="${p.minimumStock}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${not p.active}">
                                        <span class="badge badge-neutral">Inactive</span>
                                    </c:when>
                                    <c:when test="${p.stockQuantity == 0}">
                                        <span class="badge badge-danger">Out of Stock</span>
                                    </c:when>
                                    <c:when test="${p.lowStock}">
                                        <span class="badge badge-warning">Low Stock</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge badge-success">Active</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <div class="actions-cell">
                                    <a href="${pageContext.request.contextPath}/products/edit?id=${p.id}" class="btn btn-secondary btn-sm">Edit</a>
                                    <a href="${pageContext.request.contextPath}/products/movements?productId=${p.id}" class="btn btn-secondary btn-sm">History</a>
                                    <c:choose>
                                        <c:when test="${p.active}">
                                            <form method="post" action="${pageContext.request.contextPath}/products/deactivate" class="inline-form">
                                                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                                <input type="hidden" name="id" value="${p.id}">
                                                <button type="submit" class="btn btn-danger btn-sm"
                                                        data-confirm="Deactivate '${p.name}'? It will be hidden from new sales while preserving historical records.">
                                                    Deactivate
                                                </button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <form method="post" action="${pageContext.request.contextPath}/products/activate" class="inline-form">
                                                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                                <input type="hidden" name="id" value="${p.id}">
                                                <button type="submit" class="btn btn-success btn-sm">Activate</button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
            </tbody>
        </table>
    </div>

    <c:if test="${totalPages > 1}">
        <div class="pagination">
            <span>Page <c:out value="${page}"/> of <c:out value="${totalPages}"/></span>
            <div class="pagination-links">
                <c:if test="${page > 1}">
                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/products?page=${page - 1}&amp;search=${search}&amp;status=${status}&amp;sortBy=${sortBy}&amp;lowStock=${lowStock}">&larr; Previous</a>
                </c:if>
                <c:if test="${page < totalPages}">
                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/products?page=${page + 1}&amp;search=${search}&amp;status=${status}&amp;sortBy=${sortBy}&amp;lowStock=${lowStock}">Next &rarr;</a>
                </c:if>
            </div>
        </div>
    </c:if>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Quick Add Category</h2>
    </div>
    <form method="post" action="${pageContext.request.contextPath}/categories/create" class="filter-bar" style="margin-block-end: 0;">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <div class="filter-group" style="flex: 1; max-inline-size: 360px;">
            <label for="cat-name">New Category Name</label>
            <input type="text" id="cat-name" name="name" required minlength="2" maxlength="100" placeholder="e.g., Personal Care, Dairy">
        </div>
        <button type="submit" class="btn btn-secondary">Add Category</button>
    </form>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
