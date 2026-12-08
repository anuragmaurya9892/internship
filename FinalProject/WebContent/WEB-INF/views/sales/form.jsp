<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Record New Sale"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Record New Sale</h1>
        <p class="page-subtitle">Prices and totals are authoritatively calculated on the server. Stock is verified live via AJAX and locked inside a JDBC transaction.</p>
    </div>
    <a href="${pageContext.request.contextPath}/sales" class="btn btn-secondary">&larr; Back to Sales</a>
</div>

<div class="card">
    <div id="sale-client-error" class="alert alert-danger" role="alert" style="display: none;"></div>

    <form id="sale-form" method="post" action="${pageContext.request.contextPath}/sales/create"
          data-context="${pageContext.request.contextPath}">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

        <div tabindex="0" role="region" aria-label="Sale Line Items" class="table-wrapper">
            <table>
                <thead>
                <tr>
                    <th scope="col" style="min-inline-size: 260px;">Active Product</th>
                    <th scope="col" style="inline-size: 130px;">Quantity</th>
                    <th scope="col" class="num">Unit Selling Price</th>
                    <th scope="col" class="num">Estimated Line Total</th>
                    <th scope="col" style="inline-size: 90px;">Remove</th>
                </tr>
                </thead>
                <tbody id="sale-lines-body">
                <tr class="line-row">
                    <td>
                        <select name="productId" class="sale-product-select" required>
                            <option value="" data-price="0">-- Select Active Product --</option>
                            <c:forEach var="p" items="${products}">
                                <option value="${p.id}" data-price="${p.sellingPrice}">
                                    <c:out value="${p.name}"/> (<c:out value="${p.sku}"/>) — Stock: <c:out value="${p.stockQuantity}"/>
                                </option>
                            </c:forEach>
                        </select>
                        <div class="stock-status" aria-live="polite"></div>
                    </td>
                    <td>
                        <input type="number" name="quantity" class="sale-qty-input" min="1" step="1" value="1" required>
                    </td>
                    <td class="num line-unit-price">&#8377;0.00</td>
                    <td class="num line-total"><strong>&#8377;0.00</strong></td>
                    <td>
                        <button type="button" class="btn btn-secondary btn-sm remove-line-btn">&times;</button>
                    </td>
                </tr>
                </tbody>
            </table>
        </div>

        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem; margin-block-start: 1rem;">
            <button type="button" id="add-sale-line" class="btn btn-secondary">+ Add Another Product</button>
            <div style="text-align: end;">
                <div style="font-size: 0.85rem; color: var(--text-subtle);">Estimated Grand Total (Pre-tax, Undiscounted)</div>
                <div id="sale-grand-total" style="font-size: 1.6rem; font-weight: 800; font-variant-numeric: tabular-nums;">&#8377;0.00</div>
            </div>
        </div>

        <div style="margin-block-start: 1.25rem; display: flex; gap: 0.75rem;">
            <button type="submit" class="btn btn-primary">Complete Sale &amp; Deduct Stock</button>
            <a href="${pageContext.request.contextPath}/sales" class="btn btn-secondary">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
