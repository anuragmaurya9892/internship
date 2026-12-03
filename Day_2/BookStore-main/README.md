# Online Book Store (Shopping Cart)

A complete Jakarta Servlet 6.0 and HTML student mini-project built **without** databases, JSP, frameworks, or JavaScript libraries.

## Tech Stack
- **Java:** JDK 17+
- **Build Tool:** Apache Maven (`packaging = war`, `BookStore.war`)
- **Web Container:** Apache Tomcat 10.1+
- **Servlet API:** `jakarta.servlet:jakarta.servlet-api:6.0.0` (`provided`)

## Project Structure
```text
BookStore/
├── pom.xml
└── src/
    └── main/
        ├── java/com/bookstore/
        │   ├── model/Book.java
        │   ├── listener/AppListener.java
        │   ├── filter/
        │   │   ├── AuthFilter.java
        │   │   └── LogFilter.java
        │   └── servlet/
        │       ├── CartServlet.java
        │       ├── CatalogServlet.java
        │       ├── CheckoutServlet.java
        │       ├── HeaderServlet.java
        │       ├── HomeServlet.java
        │       ├── LoginServlet.java
        │       └── LogoutServlet.java
        └── webapp/
            ├── index.html
            ├── login.html
            ├── notfound.html
            └── WEB-INF/web.xml
```

## Features & Syllabus Concepts
- **Login / Logout & AuthFilter:** Hard-coded demo user (`student` / `java123`), protects `/home`, `/catalog`, `/cart`, `/checkout`, calls `req.changeSessionId()` on login to prevent session fixation, and invalidates the session on logout.
- **Remember Username Cookie:** Stores `savedUser` (`HttpOnly`, `Path=/`, 7-day max age) without ever storing the password.
- **Common Header (`HeaderServlet`):** Embedded on every page via `RequestDispatcher.include()`, showing store name (`ServletContext`), logged-in user, live cart count, and URL-rewritten links.
- **Catalogue (`CatalogServlet`):** Reads `<init-param> currency=Rs.` via `ServletConfig`, pre-loads on startup (`<load-on-startup>1</load-on-startup>`), and renders books from `ServletContext`.
- **Shopping Cart & Checkout:** Uses `HttpSession` (`LinkedHashMap<Integer, Integer>`), Post/Redirect/Get (PRG) for add/remove/checkout, URL rewriting (`encodeURL` / `encodeRedirectURL`) for cookie-less browsers, XSS escaping (`escapeHtml`), and `400`/`404` validation (`web.xml` `<error-page>` -> `notfound.html`).
- **Counters & Logging:** `AppListener` tracks live sessions (`activeUsers`) and `HomeServlet` tracks `visitCount` using thread-safe `AtomicInteger`s; `LogFilter` logs HTTP method, URI, `User-Agent`, and latency.

## Build & Run on Apache Tomcat 10.1+

1. **Build the WAR:**
   ```bash
   mvn clean package
   ```
   This generates `target/BookStore.war`.

2. **Deploy to Tomcat:**
   - **Windows:**
     ```powershell
     copy target\BookStore.war "%CATALINA_HOME%\webapps\BookStore.war"
     "%CATALINA_HOME%\bin\startup.bat"
     ```
   - **Linux / macOS:**
     ```bash
     cp target/BookStore.war "$CATALINA_HOME/webapps/BookStore.war"
     "$CATALINA_HOME/bin/startup.sh"
     ```

3. **Open in browser:**
   - App URL: `http://localhost:8080/BookStore/`
   - Demo credentials: `student` / `java123`
