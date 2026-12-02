<%@ page contentType="text/html;charset=UTF-8" %>
<%!
    int square(int number) {
        return number * number;
    }

    int cube(int number) {
        return number * number * number;
    }
%>
<html>
<body>
    <h2>Square and Cube Calculator (Scripting Elements)</h2>
    <%
        int num = 5;
        String numParam = request.getParameter("num");
        if (numParam != null && !numParam.trim().isEmpty()) {
            num = Integer.parseInt(numParam.trim());
        }
    %>
    <form action="squareCube.jsp" method="get">
        Enter Number:
        <input type="number" name="num" value="<%= num %>" required>
        <input type="submit" value="Calculate">
    </form>
    <p>Number: <%= num %></p>
    <p>Square of <%= num %> = <%= square(num) %></p>
    <p>Cube of <%= num %> = <%= cube(num) %></p>
</body>
</html>
