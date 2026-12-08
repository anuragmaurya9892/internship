<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${isEdit ? 'Edit Product' : 'Add Product'}"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1><c:out value="${isEdit ? 'Edit Product' : 'Add New Product'}"/></h1>
        <p class="page-subtitle">
            <c:choose>
                <c:when test="${isEdit}">Update product pricing, category, and reorder threshold. Stock quantity changes via Purchases and Sales.</c:when>
                <c:otherwise>Add a new SKU. Initial stock above 0 automatically creates an OPENING stock movement entry.</c:otherwise>
            </c:choose>
        </p>
    </div>
    <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary">&larr; Back to Inventory</a>
</div>

<div class="card" style="max-inline-size: 820px;">
    <form method="post" action="${pageContext.request.contextPath}${isEdit ? '/products/update' : '/products/create'}">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <c:if test="${isEdit}">
            <input type="hidden" name="id" value="${product.id}">
        </c:if>

        <div class="form-grid">
            <div class="field">
                <label for="name">Product Name</label>
                <input type="text" id="name" name="name" required minlength="2" maxlength="150"
                       value="<c:out value='${product.name}'/>" data-error="name-error">
                <div id="name-error" class="error-msg <c:if test='${not empty fieldErrors.name}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.name ? 'Enter product name (2–150 characters).' : fieldErrors.name}"/>
                </div>
            </div>

            <div class="field">
                <label for="sku">SKU (Stock Keeping Unit)</label>
                <span id="sku-hint" class="hint">Unique per business (e.g., SH-RICE-5K)</span>
                <input type="text" id="sku" name="sku" required pattern="[A-Za-z0-9._\-]{2,80}" maxlength="80"
                       value="<c:out value='${product.sku}'/>" aria-describedby="sku-hint" data-error="sku-error">
                <div id="sku-error" class="error-msg <c:if test='${not empty fieldErrors.sku}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.sku ? 'Enter a valid SKU (2–80 alphanumeric/hyphen/underscore chars).' : fieldErrors.sku}"/>
                </div>
            </div>

            <div class="field">
                <label for="categoryId">Category</label>
                <select id="categoryId" name="categoryId">
                    <option value="">-- Uncategorized --</option>
                    <c:forEach var="cat" items="${categories}">
                        <option value="${cat.id}" <c:if test="${product.categoryId == cat.id}">selected</c:if>>
                            <c:out value="${cat.name}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="field">
                <label for="minimumStock">Minimum Stock Threshold</label>
                <span id="min-hint" class="hint">Alerts trigger when stock &le; threshold</span>
                <input type="number" id="minimumStock" name="minimumStock" required min="0" step="1"
                       value="<c:out value='${empty product ? 5 : product.minimumStock}'/>"
                       aria-describedby="min-hint" data-error="minimumStock-error">
                <div id="minimumStock-error" class="error-msg <c:if test='${not empty fieldErrors.minimumStock}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.minimumStock ? 'Minimum stock must be 0 or greater.' : fieldErrors.minimumStock}"/>
                </div>
            </div>

            <div class="field">
                <label for="purchasePrice">Purchase Price (&#8377; INR)</label>
                <input type="number" id="purchasePrice" name="purchasePrice" required min="0" step="0.01"
                       value="<c:out value='${product.purchasePrice}'/>" data-error="purchasePrice-error">
                <div id="purchasePrice-error" class="error-msg <c:if test='${not empty fieldErrors.purchasePrice}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.purchasePrice ? 'Enter a valid non-negative purchase price.' : fieldErrors.purchasePrice}"/>
                </div>
            </div>

            <div class="field">
                <label for="sellingPrice">Selling Price (&#8377; INR)</label>
                <input type="number" id="sellingPrice" name="sellingPrice" required min="0" step="0.01"
                       value="<c:out value='${product.sellingPrice}'/>" data-error="sellingPrice-error">
                <div id="sellingPrice-error" class="error-msg <c:if test='${not empty fieldErrors.sellingPrice}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.sellingPrice ? 'Enter a valid non-negative selling price.' : fieldErrors.sellingPrice}"/>
                </div>
            </div>

            <c:if test="${not isEdit}">
                <div class="field">
                    <label for="stockQuantity">Initial Opening Stock</label>
                    <span id="stock-hint" class="hint">Records an OPENING movement if &gt; 0</span>
                    <input type="number" id="stockQuantity" name="stockQuantity" required min="0" step="1"
                           value="<c:out value='${empty product ? 0 : product.stockQuantity}'/>"
                           aria-describedby="stock-hint" data-error="stockQuantity-error">
                    <div id="stockQuantity-error" class="error-msg <c:if test='${not empty fieldErrors.stockQuantity}'>visible</c:if>">
                        <c:out value="${empty fieldErrors.stockQuantity ? 'Initial stock must be 0 or greater.' : fieldErrors.stockQuantity}"/>
                    </div>
                </div>
            </c:if>

            <div class="field full">
                <label for="description">Description (Optional)</label>
                <textarea id="description" name="description" maxlength="500"><c:out value="${product.description}"/></textarea>
            </div>
        </div>

        <div style="display: flex; gap: 0.75rem; margin-block-start: 0.5rem;">
            <button type="submit" class="btn btn-primary">
                <c:out value="${isEdit ? 'Save Changes' : 'Create Product'}"/>
            </button>
            <a href="${pageContext.request.contextPath}/products" class="btn btn-secondary">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
