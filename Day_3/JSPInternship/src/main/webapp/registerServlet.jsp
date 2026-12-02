<%@ page contentType="text/html;charset=UTF-8" %>
<html>
<body>
    <h2>Student Registration (JSP + Servlet)</h2>
    <form action="registerStudent" method="post">
        Name:
        <input type="text" name="name" required>
        <br><br>

        Roll Number:
        <input type="text" name="roll" required>
        <br><br>

        Department:
        <select name="department">
            <option>Computer Engineering</option>
            <option>Information Technology</option>
            <option>AI &amp; DS</option>
        </select>
        <br><br>

        <input type="submit" value="Register">
    </form>
</body>
</html>
