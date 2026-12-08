<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Expenses"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Operating Expenses</h1>
        <p class="page-subtitle">Filtered total: <strong>&#8377;<fmt:formatNumber value="${filteredTotal}" minFractionDigits="2" maxFractionDigits="2"/></strong> (<c:out value="${fromDate}"/> to <c:out value="${toDate}"/>)</p>
    </div>
    <a href="${pageContext.request.contextPath}/reports/expenses?from=${fromDate}&amp;to=${toDate}" class="btn btn-secondary">Expense Report</a>
</div>

<div class="grid-sidebar">
    <div>
        <div class="card">
            <form method="get" action="${pageContext.request.contextPath}/expenses" class="filter-bar">
                <div class="filter-group">
                    <label for="from">From</label>
                    <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
                </div>
                <div class="filter-group">
                    <label for="to">To</label>
                    <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
                </div>
                <div class="filter-group">
                    <label for="category">Category</label>
                    <select id="category" name="category">
                        <option value="ALL" <c:if test="${category eq 'ALL'}">selected</c:if>>All Categories</option>
                        <c:forEach var="cat" items="${standardCategories}">
                            <option value="${cat}" <c:if test="${category eq cat}">selected</c:if>><c:out value="${cat}"/></option>
                        </c:forEach>
                    </select>
                </div>
                <div class="filter-group" style="flex: 1;">
                    <label for="search">Search</label>
                    <input type="text" id="search" name="search" value="<c:out value='${search}'/>" placeholder="Description or category...">
                </div>
                <button type="submit" class="btn btn-primary">Filter</button>
            </form>

            <div tabindex="0" role="region" aria-label="Expenses Table" class="table-wrapper">
                <table>
                    <thead>
                    <tr>
                        <th scope="col">Date</th>
                        <th scope="col">Category</th>
                        <th scope="col">Description</th>
                        <th scope="col" class="num">Amount</th>
                        <th scope="col">Action</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty expenses}">
                            <tr><td colspan="5" class="empty-state">No expenses recorded in this date range.</td></tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="e" items="${expenses}">
                                <tr>
                                    <td><c:out value="${e.formattedExpenseDate}"/></td>
                                    <td><span class="badge badge-neutral"><c:out value="${e.category}"/></span></td>
                                    <td><c:out value="${empty e.description ? '—' : e.description}"/></td>
                                    <td class="num"><strong>&#8377;<fmt:formatNumber value="${e.amount}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                                    <td>
                                        <a href="${pageContext.request.contextPath}/expenses?editId=${e.id}&amp;from=${fromDate}&amp;to=${toDate}" class="btn btn-secondary btn-sm">Edit</a>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>
        </div>

        <c:if test="${not empty categoryTotals}">
            <div class="card">
                <div class="card-header">
                    <h2 class="card-title">Category Breakdown (Selected Period)</h2>
                </div>
                <div class="hbar-list">
                    <c:forEach var="ct" items="${categoryTotals}">
                        <div class="hbar-item">
                            <div class="hbar-meta">
                                <span><strong><c:out value="${ct.category}"/></strong> (<c:out value="${ct.count}"/> entries)</span>
                                <span><strong>&#8377;<fmt:formatNumber value="${ct.total}" minFractionDigits="2" maxFractionDigits="2"/></strong></span>
                            </div>
                            <div class="hbar-track">
                                <div class="hbar-fill" style="inline-size: ${ct.barPercent}%;"></div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </div>
        </c:if>
    </div>

    <div class="card">
        <div class="card-header">
            <h2 class="card-title"><c:out value="${not empty editExpense ? 'Edit Expense' : 'Record Expense'}"/></h2>
            <c:if test="${not empty editExpense}">
                <a href="${pageContext.request.contextPath}/expenses" class="btn btn-secondary btn-sm">Cancel</a>
            </c:if>
        </div>
        <form method="post" action="${pageContext.request.contextPath}${not empty editExpense ? '/expenses/update' : '/expenses/create'}">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <c:if test="${not empty editExpense}">
                <input type="hidden" name="id" value="${editExpense.id}">
            </c:if>

            <div class="field">
                <label for="exp-cat">Category</label>
                <select id="exp-cat" name="category" required>
                    <option value="">-- Select Category --</option>
                    <c:forEach var="cat" items="${standardCategories}">
                        <option value="${cat}" <c:if test="${editExpense.category eq cat}">selected</c:if>><c:out value="${cat}"/></option>
                    </c:forEach>
                </select>
            </div>

            <div class="field">
                <label for="exp-amount">Amount (&#8377; INR)</label>
                <input type="number" id="exp-amount" name="amount" required min="0.01" step="0.01"
                       value="<c:out value='${editExpense.amount}'/>" data-error="exp-amt-err">
                <div id="exp-amt-err" class="error-msg">Enter a positive expense amount.</div>
            </div>

            <div class="field">
                <label for="exp-date">Expense Date</label>
                <input type="date" id="exp-date" name="expenseDate" required
                       value="<c:out value='${empty editExpense ? todayDate : editExpense.expenseDate}'/>">
            </div>

            <div class="field">
                <label for="exp-desc">Description</label>
                <textarea id="exp-desc" name="description" maxlength="500" placeholder="Details, bill reference, vendor..."><c:out value="${editExpense.description}"/></textarea>
            </div>

            <button type="submit" class="btn btn-primary" style="inline-size: 100%;">
                <c:out value="${not empty editExpense ? 'Update Expense' : 'Save Expense'}"/>
            </button>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
