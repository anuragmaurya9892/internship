<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Suppliers"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Suppliers</h1>
        <p class="page-subtitle">Manage vendor profiles and compare recorded purchase prices across suppliers.</p>
    </div>
    <div class="page-actions">
        <a href="${pageContext.request.contextPath}/suppliers/prices" class="btn btn-secondary">Compare Supplier Prices</a>
        <a href="${pageContext.request.contextPath}/purchases/new" class="btn btn-primary">+ New Purchase Order</a>
    </div>
</div>

<div class="grid-sidebar">
    <div class="card">
        <form method="get" action="${pageContext.request.contextPath}/suppliers" class="filter-bar">
            <div class="filter-group" style="flex: 1;">
                <label for="search">Search Suppliers</label>
                <input type="text" id="search" name="search" placeholder="Name, contact person, phone..." value="<c:out value='${search}'/>">
            </div>
            <div class="filter-group">
                <label for="status">Status</label>
                <select id="status" name="status">
                    <option value="ALL" <c:if test="${status eq 'ALL'}">selected</c:if>>All</option>
                    <option value="ACTIVE" <c:if test="${status eq 'ACTIVE'}">selected</c:if>>Active</option>
                    <option value="INACTIVE" <c:if test="${status eq 'INACTIVE'}">selected</c:if>>Inactive</option>
                </select>
            </div>
            <button type="submit" class="btn btn-primary">Filter</button>
        </form>

        <div tabindex="0" role="region" aria-label="Suppliers Table" class="table-wrapper">
            <table>
                <thead>
                <tr>
                    <th scope="col">Supplier</th>
                    <th scope="col">Contact Person</th>
                    <th scope="col">Phone / Email</th>
                    <th scope="col">Status</th>
                    <th scope="col">Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:choose>
                    <c:when test="${empty suppliers}">
                        <tr><td colspan="5" class="empty-state">No suppliers found. Add your first supplier on the right.</td></tr>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="s" items="${suppliers}">
                            <tr>
                                <td>
                                    <strong><c:out value="${s.name}"/></strong>
                                    <c:if test="${not empty s.address}">
                                        <div style="font-size: 0.78rem; color: var(--text-subtle);"><c:out value="${s.address}"/></div>
                                    </c:if>
                                </td>
                                <td><c:out value="${empty s.contactPerson ? '—' : s.contactPerson}"/></td>
                                <td>
                                    <c:if test="${not empty s.phone}"><div><c:out value="${s.phone}"/></div></c:if>
                                    <c:if test="${not empty s.email}"><div style="font-size: 0.78rem; color: var(--text-subtle);"><c:out value="${s.email}"/></div></c:if>
                                </td>
                                <td>
                                    <span class="badge ${s.active ? 'badge-success' : 'badge-neutral'}">
                                        <c:out value="${s.active ? 'Active' : 'Inactive'}"/>
                                    </span>
                                </td>
                                <td>
                                    <div class="actions-cell">
                                        <a href="${pageContext.request.contextPath}/suppliers?editId=${s.id}" class="btn btn-secondary btn-sm">Edit</a>
                                        <c:choose>
                                            <c:when test="${s.active}">
                                                <form method="post" action="${pageContext.request.contextPath}/suppliers/deactivate" class="inline-form">
                                                    <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                                    <input type="hidden" name="id" value="${s.id}">
                                                    <button type="submit" class="btn btn-danger btn-sm" data-confirm="Deactivate supplier '${s.name}'?">Deactivate</button>
                                                </form>
                                            </c:when>
                                            <c:otherwise>
                                                <form method="post" action="${pageContext.request.contextPath}/suppliers/activate" class="inline-form">
                                                    <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                                    <input type="hidden" name="id" value="${s.id}">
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
    </div>

    <div class="card">
        <div class="card-header">
            <h2 class="card-title"><c:out value="${not empty editSupplier ? 'Edit Supplier' : 'Add Supplier'}"/></h2>
            <c:if test="${not empty editSupplier}">
                <a href="${pageContext.request.contextPath}/suppliers" class="btn btn-secondary btn-sm">Cancel Edit</a>
            </c:if>
        </div>
        <form method="post" action="${pageContext.request.contextPath}${not empty editSupplier ? '/suppliers/update' : '/suppliers/create'}">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <c:if test="${not empty editSupplier}">
                <input type="hidden" name="id" value="${editSupplier.id}">
            </c:if>

            <div class="field">
                <label for="s-name">Supplier Name</label>
                <input type="text" id="s-name" name="name" required minlength="2" maxlength="150"
                       value="<c:out value='${editSupplier.name}'/>" data-error="sname-err">
                <div id="sname-err" class="error-msg">Enter supplier name (2–150 characters).</div>
            </div>
            <div class="field">
                <label for="s-contact">Contact Person</label>
                <input type="text" id="s-contact" name="contactPerson" maxlength="120"
                       value="<c:out value='${editSupplier.contactPerson}'/>">
            </div>
            <div class="field">
                <label for="s-phone">Phone</label>
                <input type="tel" id="s-phone" name="phone" pattern="[0-9+\-\s()]{7,20}"
                       value="<c:out value='${editSupplier.phone}'/>" data-error="sphone-err">
                <div id="sphone-err" class="error-msg">Enter a valid phone number.</div>
            </div>
            <div class="field">
                <label for="s-email">Email</label>
                <input type="email" id="s-email" name="email" maxlength="190"
                       value="<c:out value='${editSupplier.email}'/>" data-error="semail-err">
                <div id="semail-err" class="error-msg">Enter a valid email address.</div>
            </div>
            <div class="field">
                <label for="s-address">Address</label>
                <textarea id="s-address" name="address" maxlength="255"><c:out value="${editSupplier.address}"/></textarea>
            </div>
            <button type="submit" class="btn btn-primary" style="inline-size: 100%;">
                <c:out value="${not empty editSupplier ? 'Update Supplier' : 'Save Supplier'}"/>
            </button>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
