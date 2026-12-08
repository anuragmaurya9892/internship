<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:choose>
    <c:when test="${not empty sessionScope.userId and sessionScope.role eq 'ADMIN'}">
        <c:redirect url="/admin/businesses"/>
    </c:when>
    <c:when test="${not empty sessionScope.userId}">
        <c:redirect url="/dashboard"/>
    </c:when>
    <c:otherwise>
        <c:redirect url="/login"/>
    </c:otherwise>
</c:choose>
