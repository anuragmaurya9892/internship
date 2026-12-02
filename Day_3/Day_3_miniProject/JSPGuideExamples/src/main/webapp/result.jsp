<%-- result.jsp: fill the bean from the form parameters name and marks --%>
<%@ page contentType="text/html; charset=UTF-8" %>
<jsp:useBean id="st" class="com.demo.Student" scope="request" />
<jsp:setProperty name="st" property="*" />
<p>Name: <jsp:getProperty name="st" property="name" /></p>
<p>Marks: <jsp:getProperty name="st" property="marks" /></p>
<jsp:include page="footer.jsp">
    <jsp:param name="year" value="2026" />
</jsp:include>
