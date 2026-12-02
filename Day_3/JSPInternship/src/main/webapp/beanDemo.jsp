<%@ page contentType="text/html;charset=UTF-8" %>
<html>
<body>
    <h2>JSP Action Tags and JavaBean Demo</h2>

    <jsp:include page="display.jsp">
        <jsp:param name="student" value="Anurag Maurya" />
    </jsp:include>

    <jsp:useBean id="student" class="com.tcet.Student" scope="request" />
    <jsp:setProperty name="student" property="name" value="Anurag Maurya" />
    <p>Student Name: <jsp:getProperty name="student" property="name" /></p>
</body>
</html>
