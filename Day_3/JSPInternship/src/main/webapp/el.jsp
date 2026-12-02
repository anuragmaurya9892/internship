<html>
<body>
    <form action="el.jsp" method="get">
        Enter name:
        <input type="text" name="name">
        <input type="submit" value="Submit">
    </form>
    <h3>Welcome ${param.name}</h3>
</body>
</html>
