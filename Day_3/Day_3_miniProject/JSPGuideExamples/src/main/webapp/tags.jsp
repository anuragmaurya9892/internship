<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="my" uri="http://example.com/tags/my" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="user" value="Anurag" scope="session" />
<html><body>
<p><my:hello name="Asha" /></p>
<p><my:hello name="${sessionScope.user}" /></p>
<p><my:upper>this text becomes capital letters</my:upper></p>
<p><my:repeat times="3">Hi </my:repeat></p>
</body></html>
