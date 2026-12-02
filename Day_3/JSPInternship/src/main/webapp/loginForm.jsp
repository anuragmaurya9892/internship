<%@ page contentType="text/html;charset=UTF-8" %>
<html>
<body>
    <h2>Login Form</h2>
    <form action="welcomeUser.jsp" method="post">
        Username:
        <input type="text" name="username" required>
        <br><br>
        Password:
        <input type="password" name="password" required>
        <br><br>
        <input type="submit" value="Login">
    </form>
</body>
</html>
