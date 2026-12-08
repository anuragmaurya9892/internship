<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Expense Report"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Expense Report</h1>
        <p class="page-subtitle">Recorded operating expenses from <c:out value="${fromDate}"/> to <c:out value="${toDate}"/>.</p>
    </div>
    <a href="${pageContext.request.contextPath}/reports/export?type=expenses&amp;from=${fromDate}&amp;to=${toDate}" class="btn btn-primary">Export CSV</a>
</div>

<%@ include file="/WEB-INF/views/reports/tabs.jspf" %>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/reports/expenses" class="filter-bar" style="margin-block-end: 0;">
        <div class="filter-group">
            <label for="from">From Date</label>
            <input type="date" id="from" name="from" value="<c:out value='${fromDate}'/>">
        </div>
        <div class="filter-group">
            <label for="to">To Date</label>
            <input type="date" id="to" name="to" value="<c:out value='${toDate}'/>">
        </div>
        <button type="submit" class="btn btn-primary">Run Report</button>
    </form>
</div>

<div class="grid-2">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Total Operating Expenses</h2>
        </div>
        <div class="kpi-value" style="margin-block-end: 1rem;">&#8377;<fmt:formatNumber value="${totalExpenses}" minFractionDigits="2" maxFractionDigits="2"/></div>
        <div class="hbar-list">
            <c:forEach var="ct" items="${categoryTotals}">
                <div class="hbar-item">
                    <div class="hbar-meta">
                        <span><strong><c:out value="${ct.category}"/></strong> (<c:out value="${ct.count}"/>)</span>
                        <span>&#8377;<fmt:formatNumber value="${ct.total}" minFractionDigits="2" maxFractionDigits="2"/></span>
                    </div>
                    <div class="hbar-track"><div class="hbar-fill" style="inline-size: ${ct.barPercent}%;"></div></div>
                </div>
            </c:forEach>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Expense Ledger</h2>
        </div>
        <div tabindex="0" role="region" aria-label="Expense Report Rows" class="table-wrapper">
            <table>
                <thead>
                <tr>
                    <th scope="col">Date</th>
                    <th scope="col">Category</th>
                    <th scope="col">Description</th>
                    <th scope="col" class="num">Amount</th>
                </tr>
                </thead>
                <tbody>
                <c:choose>
                    <c:when test="${empty expenses}">
                        <tr><td colspan="4" class="empty-state">No expenses recorded in this range.</td></tr>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="e" items="${expenses}">
                            <tr>
                                <td><c:out value="${e.formattedExpenseDate}"/></td>
                                <td><c:out value="${e.category}"/></td>
                                <td><c:out value="${e.description}"/></td>
                                <td class="num"><strong>&#8377;<fmt:formatNumber value="${e.amount}" minFractionDigits="2" maxFractionDigits="2"/></strong></td>
                            </tr>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
                </tbody>
            </table>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
