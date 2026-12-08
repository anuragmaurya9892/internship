<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Create Draft Purchase"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Create Draft Purchase Order</h1>
        <p class="page-subtitle">Saves a DRAFT purchase order without changing stock. Mark as RECEIVED once goods arrive.</p>
    </div>
    <a href="${pageContext.request.contextPath}/purchases" class="btn btn-secondary">&larr; Back to Purchases</a>
</div>

<div class="card">
    <form id="purchase-form" method="post" action="${pageContext.request.contextPath}/purchases/create">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

        <div class="field" style="max-inline-size: 420px;">
            <label for="supplierId">Supplier</label>
            <select id="supplierId" name="supplierId" required>
                <option value="">-- Select Active Supplier --</option>
                <c:forEach var="sup" items="${suppliers}">
                    <option value="${sup.id}"><c:out value="${sup.name}"/></option>
                </c:forEach>
            </select>
        </div>

        <div tabindex="0" role="region" aria-label="Purchase Order Lines" class="table-wrapper">
            <table>
                <thead>
                <tr>
                    <th scope="col" style="min-inline-size: 260px;">Product</th>
                    <th scope="col" style="inline-size: 130px;">Quantity</th>
                    <th scope="col" style="inline-size: 160px;">Unit Cost (&#8377;)</th>
                    <th scope="col" class="num">Line Total</th>
                    <th scope="col" style="inline-size: 90px;">Remove</th>
                </tr>
                </thead>
                <tbody id="purchase-lines-body">
                <tr class="line-row">
                    <td>
                        <select name="productId" class="purchase-product-select" required>
                            <option value="" data-cost="">-- Select Product --</option>
                            <c:forEach var="p" items="${products}">
                                <option value="${p.id}" data-cost="${p.purchasePrice}">
                                    <c:out value="${p.name}"/> (<c:out value="${p.sku}"/>) — Current Stock: <c:out value="${p.stockQuantity}"/>
                                </option>
                            </c:forEach>
                        </select>
                    </td>
                    <td>
                        <input type="number" name="quantity" class="purchase-qty-input" min="1" step="1" value="10" required>
                    </td>
                    <td>
                        <input type="number" name="unitCost" class="purchase-cost-input" min="0" step="0.01" placeholder="0.00" required>
                    </td>
                    <td class="num line-total"><strong>&#8377;0.00</strong></td>
                    <td>
                        <button type="button" class="btn btn-secondary btn-sm remove-line-btn">&times;</button>
                    </td>
                </tr>
                </tbody>
            </table>
        </div>

        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem; margin-block-start: 1rem;">
            <button type="button" id="add-purchase-line" class="btn btn-secondary">+ Add Product Line</button>
            <div style="text-align: end;">
                <div style="font-size: 0.85rem; color: var(--text-subtle);">Estimated Order Total</div>
                <div id="purchase-grand-total" style="font-size: 1.6rem; font-weight: 800; font-variant-numeric: tabular-nums;">&#8377;0.00</div>
            </div>
        </div>

        <div style="margin-block-start: 1.25rem; display: flex; gap: 0.75rem;">
            <button type="submit" class="btn btn-primary">Save Draft Purchase</button>
            <a href="${pageContext.request.contextPath}/purchases" class="btn btn-secondary">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
