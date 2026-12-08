<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Business Insights"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Rule-Based Business Insights</h1>
        <p class="page-subtitle">Deterministic operational diagnostics computed over the last <strong><c:out value="${lookbackDays}"/> days</strong> vs the preceding <strong><c:out value="${lookbackDays}"/> days</strong>.</p>
    </div>
    <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-secondary">&larr; Dashboard</a>
</div>

<section class="kpi-grid">
    <div class="kpi-card kpi-danger">
        <div class="kpi-label">Critical Alerts</div>
        <div class="kpi-value"><c:out value="${criticalCount}"/></div>
    </div>
    <div class="kpi-card kpi-warning">
        <div class="kpi-label">Warnings</div>
        <div class="kpi-value"><c:out value="${warningCount}"/></div>
    </div>
    <div class="kpi-card kpi-info">
        <div class="kpi-label">Opportunities &amp; Info</div>
        <div class="kpi-value"><c:out value="${infoCount}"/></div>
    </div>
</section>

<div class="card">
    <form method="get" action="${pageContext.request.contextPath}/insights" class="filter-bar" style="margin-block-end: 1.25rem;">
        <div class="filter-group">
            <label for="days">Lookback Period</label>
            <select id="days" name="days">
                <option value="14" <c:if test="${lookbackDays == 14}">selected</c:if>>Last 14 Days</option>
                <option value="30" <c:if test="${lookbackDays == 30}">selected</c:if>>Last 30 Days</option>
                <option value="60" <c:if test="${lookbackDays == 60}">selected</c:if>>Last 60 Days</option>
                <option value="90" <c:if test="${lookbackDays == 90}">selected</c:if>>Last 90 Days</option>
            </select>
        </div>
        <div class="filter-group">
            <label for="severity">Severity Filter</label>
            <select id="severity" name="severity">
                <option value="ALL" <c:if test="${severity eq 'ALL'}">selected</c:if>>All Severities</option>
                <option value="CRITICAL" <c:if test="${severity eq 'CRITICAL'}">selected</c:if>>Critical Only</option>
                <option value="WARNING" <c:if test="${severity eq 'WARNING'}">selected</c:if>>Warnings Only</option>
                <option value="INFO" <c:if test="${severity eq 'INFO'}">selected</c:if>>Info Only</option>
            </select>
        </div>
        <button type="submit" class="btn btn-primary">Refresh Insights</button>
    </form>

    <c:choose>
        <c:when test="${empty insights}">
            <p class="empty-state">No insights match the selected severity filter for this lookback period.</p>
        </c:when>
        <c:otherwise>
            <div class="insight-list">
                <c:forEach var="ins" items="${insights}">
                    <article class="insight-card severity-${ins.severity}">
                        <div class="insight-top">
                            <span class="badge ${ins.severity eq 'CRITICAL' ? 'badge-danger' : (ins.severity eq 'WARNING' ? 'badge-warning' : 'badge-info')}">
                                <c:out value="${ins.severity}"/> &bull; <c:out value="${ins.category}"/>
                            </span>
                            <a href="${pageContext.request.contextPath}${ins.actionPath}" class="btn btn-secondary btn-sm">
                                <c:out value="${ins.actionLabel}"/>
                            </a>
                        </div>
                        <h2 class="insight-title"><c:out value="${ins.title}"/></h2>
                        <p class="insight-explain"><c:out value="${ins.explanation}"/></p>
                        <p class="insight-rec"><strong>Recommended action:</strong> <c:out value="${ins.recommendation}"/></p>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
