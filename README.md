# Java Web & Full-Stack Internship

Coursework, practical examples, and mini-projects from the Java Web Development Internship, covering Core Java, Jakarta Servlets, JSP/JSTL/MVC, jQuery/AJAX, and JDBC with MySQL.

## Repository Overview

| Day | Folder | Topics & Projects | Tech Stack |
|---|---|---|---|
| **Day 1** | [`Day_1/Day_1_miniProject`](Day_1/Day_1_miniProject) | Library Management System (console mini-project) | Core Java (Collections, Generics, Streams, Serialization) |
| **Day 2** | [`Day_2/servlet-project-main`](Day_2/servlet-project-main) | Servlet lifecycle, scopes, cookies, sessions, filters & listeners | Jakarta Servlet 6.0, Tomcat 10.1 |
| **Day 2** | [`Day_2/BookStore-main`](Day_2/BookStore-main) | Online Book Store & Shopping Cart (Servlet mini-project) | Jakarta Servlet 6.0, Maven WAR, Tomcat 10.1 |
| **Day 3** | [`Day_3/JSPInternship`](Day_3/JSPInternship) | JSP complete notes examples (directives, EL, JSTL, Beans, custom tags) | JSP, JSTL, Jakarta Servlet, Maven WAR, Tomcat 10.1 |
| **Day 3** | [`Day_3/Day_3_miniProject/JSPGuideExamples`](Day_3/Day_3_miniProject/JSPGuideExamples) | JSP Guide code samples (sections 1–9: lifecycle, EL, JSTL, custom tags, MVC) | JSP, JSTL, Maven WAR, Tomcat 10.1 |
| **Day 3** | [`Day_3/Day_3_miniProject/StudentApp`](Day_3/Day_3_miniProject/StudentApp) | Student Record Management System (MVC mini-project) | JSP, Servlets, MVC, Maven WAR, Tomcat 10.1 |
| **Day 4** | [`Day_4`](Day_4) | 14 jQuery & AJAX examples + Student Management Dashboard mini-project | HTML5, CSS3, jQuery 3.7.1, AJAX |
| **Day 5** | [`Day_5_and_Day_6/JDBCPrograms`](Day_5_and_Day_6/JDBCPrograms) | Core JDBC CRUD, `CallableStatement`, `ResultSetMetaData` | Java, JDBC, MySQL Connector/J |
| **Day 5** | [`Day_5_and_Day_6/Day_5_miniProject`](Day_5_and_Day_6/Day_5_miniProject) | Student Management System (console JDBC mini-project) | Java, JDBC, MySQL |
| **Day 6** | [`Day_5_and_Day_6/JDBCProgram_Day_6/examples`](Day_5_and_Day_6/JDBCProgram_Day_6/examples) | JDBC data types, execute methods, updatable `ResultSet`, transactions & savepoints, batch processing, DAO pattern | Java, JDBC, MySQL |
| **Day 6** | [`Day_5_and_Day_6/JDBCProgram_Day_6/miniProject`](Day_5_and_Day_6/JDBCProgram_Day_6/miniProject) | Bank Account Management System (DAO & Transaction mini-project) | Java, JDBC, MySQL |

---

## Prerequisites

- **Java:** JDK 17 or higher
- **Build Tool:** Apache Maven 3.8+ (for Day 2 `BookStore-main` and Day 3 projects)
- **Web Container:** Apache Tomcat 10.1+ (Jakarta EE 10 / `jakarta.servlet.*`)
- **Database:** MySQL 8+ (for Day 5 & Day 6 JDBC projects; `mysql-connector-j-26.10.0.jar` is bundled in `Day_5_and_Day_6/JDBCPrograms/Lib/`)
- **Static Server:** VS Code Live Server or Python `http.server` (recommended for Day 4 AJAX / `.load()` examples)

---

## Day 1 — Core Java Mini Project

**Folder:** [`Day_1/Day_1_miniProject`](Day_1/Day_1_miniProject)

- **`LibraryManagementSystem.java`** — Menu-driven console application using Generics (`Repository<T>`), Collections (`LinkedHashMap`, `HashSet`, FIFO `Queue` waiting list, bounded `LinkedList` activity log), `Comparable`, Java Streams, object serialization (`library-data.ser`), and issued-books report export (`report.txt`).

### Run (PowerShell)

```powershell
cd Day_1
javac Day_1_miniProject\LibraryManagementSystem.java
java Day_1_miniProject.LibraryManagementSystem
```

---

## Day 2 — Jakarta Servlets

### 1. Servlet Concepts (`Day_2/servlet-project-main`)

Demonstrates core Jakarta Servlet API concepts including lifecycle (`LifeCycleServlet`), `ServletConfig`/`ServletContext`, request/session/application scopes, `RequestDispatcher`, cookies, URL rewriting, login/logout sessions, `AuthFilter`, `LogFilter`, and `AppListener`.

### 2. Online Book Store Mini Project (`Day_2/BookStore-main`)

A Jakarta Servlet 6.0 shopping cart web app built without JSP or external frameworks. Includes session-based cart management, `AuthFilter` protection, `Remember Username` cookies, PRG (Post/Redirect/Get), URL rewriting, XSS escaping, custom error pages, and thread-safe active user / visit counters. See [`Day_2/BookStore-main/README.md`](Day_2/BookStore-main/README.md) for full details.

### Build & Deploy `BookStore-main` (Tomcat 10.1+)

```powershell
cd Day_2\BookStore-main
mvn clean package
Copy-Item target\BookStore.war C:\path\to\apache-tomcat-10.1\webapps\
C:\path\to\apache-tomcat-10.1\bin\startup.bat
```

- **URL:** <http://localhost:8080/BookStore/>
- **Demo Credentials:** `student` / `java123`

---

## Day 3 — JSP, EL, JSTL, Custom Tags & MVC

- **[`Day_3/JSPInternship`](Day_3/JSPInternship):** Examples from *Day 3 JSP Internship Complete Notes* (directives, scriptlets/declarations/expressions, implicit objects, JavaBeans, EL, JSTL, tag files & TLD custom tags, sessions, and Servlet-JSP forwarding).
- **[`Day_3/Day_3_miniProject/JSPGuideExamples`](Day_3/Day_3_miniProject/JSPGuideExamples):** Code samples from sections 1–9 of `Day_3.pdf` (lifecycle, error pages, EL, JSTL, `HelloTag`/`RepeatTag`/`UpperTag`, `box.tag`, forms, MVC).
- **[`Day_3/Day_3_miniProject/StudentApp`](Day_3/Day_3_miniProject/StudentApp):** Student Record Management System MVC mini-project (section 10 of `Day_3.pdf`).

### Build & Deploy a Day 3 Project (Tomcat 10.1+, JDK 17+)

```powershell
cd Day_3\JSPInternship          # or Day_3\Day_3_miniProject\StudentApp, or Day_3\Day_3_miniProject\JSPGuideExamples
mvn clean package
Copy-Item target\*.war C:\path\to\apache-tomcat-10.1\webapps\
C:\path\to\apache-tomcat-10.1\bin\startup.bat
```

- **JSPInternship:** <http://localhost:8080/JSPInternship-1.0/> *(rename the WAR to `JSPInternship.war` for `/JSPInternship/`)*
- **StudentApp:** <http://localhost:8080/StudentApp/>
- **GuideExamples:** <http://localhost:8080/GuideExamples/>

---

## Day 4 — jQuery & AJAX

**Folder:** [`Day_4`](Day_4)

Open `Day_4/index.html` to browse all 14 progressive examples and the integrated mini-project:

- **Examples (`Day_4/examples/`):**
  1. `01_first_jquery.html` — Basic syntax & `hide()`
  2. `02_selectors.html` — `#id` and `.class` selectors, `text()`, `css()`
  3. `03_events.html` — Mouse (`mouseenter`, `mouseleave`) & keyboard (`keyup`) events
  4. `04_effects_hide_show_toggle.html` — `hide()`, `show()`, `toggle()`
  5. `05_effects_slide.html` — `slideToggle()`
  6. `06_custom_animation.html` — `animate()`
  7. `07_html_manipulation.html` — `append()`, `remove()`
  8. `08_text_html_val.html` — Comparing `text()`, `html()`, and `val()`
  9. `09_dom_traversing.html` — `parent()`, `siblings()`, `children()`
  10. `10_ajax_get.html` — Fetching data with `$.get()` and `.fail()`
  11. `11_ajax_method.html` — Full `$.ajax()` request handling
  12. `12_form_validation.html` — Student registration form validation with regex
  13. `13_dynamic_content.html` — Dynamically adding student records
  14. `14_load_external/` — Loading external HTML (`student.html`) with `.load()`
- **Mini Project (`Day_4/mini-project/`):** **Student Management Dashboard** combining form validation, dynamic DOM manipulation, effects, traversing, and event delegation.

### Run Locally

Serve the `Day_4` directory with VS Code **Live Server** (right-click `Day_4/index.html` → *Open with Live Server*) or Python so AJAX and `.load()` requests work properly:

```powershell
cd Day_4
python -m http.server 5500
# Open http://localhost:5500/
```

---

## Day 5 & Day 6 — JDBC & MySQL

**Folder:** [`Day_5_and_Day_6`](Day_5_and_Day_6)

### Contents

1. **JDBC Fundamentals ([`Day_5_and_Day_6/JDBCPrograms`](Day_5_and_Day_6/JDBCPrograms)):**
   - `JDBCConnection.java` — Basic MySQL connection check
   - `InsertStudent.java`, `DisplayStudent.java`, `UpdateStudent.java`, `DeleteStudent.java` — CRUD operations with `PreparedStatement`
   - `CallableDemo.java` — Invoking a stored procedure (`{CALL getStudent()}`) via `CallableStatement`
   - `MetadataDemo.java` — Inspecting columns via `ResultSetMetaData`
   - `Lib/mysql-connector-j-26.10.0.jar` — Bundled MySQL JDBC Driver

2. **Day 5 Mini Project ([`Day_5_and_Day_6/Day_5_miniProject`](Day_5_and_Day_6/Day_5_miniProject)):**
   - **Student Management System (`StudentDB.java`, `DBConnection.java`):** 7-option CLI supporting add (with generated keys & regex email validation), view all (dynamic headers via `ResultSetMetaData`), search by ID or name, update, delete, and table metadata inspection.

3. **Day 6 Advanced JDBC Examples ([`Day_5_and_Day_6/JDBCProgram_Day_6/examples`](Day_5_and_Day_6/JDBCProgram_Day_6/examples)):**
   - `JdbcDataTypesDemo.java` — `BigDecimal`, `java.sql.Date`, `Timestamp`, `boolean`, `byte[]`
   - `ExecuteMethodsDemo.java` — Comparing `execute()`, `executeQuery()`, and `executeUpdate()`
   - `UpdatableResultSetDemo.java` — Scrollable & updatable `ResultSet` (`TYPE_SCROLL_INSENSITIVE`, `CONCUR_UPDATABLE`)
   - `ExceptionAndWarningDemo.java` — Chained `SQLException` and `SQLWarning` handling
   - `TransactionAndSavepointDemo.java` — Manual `commit()`, full `rollback()`, and partial rollback using `Savepoint`
   - `BatchProcessingDemo.java` — Bulk inserts with `addBatch()` / `executeBatch()`
   - `Student.java`, `StudentDAO.java`, `StudentDAODemo.java` — DAO design pattern CRUD example

4. **Day 6 Mini Project ([`Day_5_and_Day_6/JDBCProgram_Day_6/miniProject`](Day_5_and_Day_6/JDBCProgram_Day_6/miniProject)):**
   - **Bank Account Management System (`BankApp.java`):** Pure JDBC + DAO architecture (`Account`, `AccountDAO`, `Transaction`, `TransactionDAO`, `DBConnection`) with custom exceptions (`AccountNotFoundException`, `InsufficientBalanceException`), `schema.sql`, and `sample_output.txt`.
   - **Features:** Create account, deposit, withdraw, atomic fund transfer (manual transaction commit/rollback), view account details & all accounts, last-5 mini statement, batch account creation, and bonus balance update via updatable `ResultSet`.

### Database Configuration

All JDBC programs connect to local MySQL on `localhost:3306` using `USER = "root"` and `PASSWORD = "root"` by default. Update the credentials in the respective `*Connection*.java` file if your local MySQL setup differs.

- **For Day 5 Mini Project & Day 6 Examples (`studentdb`):**
  ```sql
  CREATE DATABASE IF NOT EXISTS studentdb;
  USE studentdb;

  CREATE TABLE IF NOT EXISTS students (
      id INT PRIMARY KEY AUTO_INCREMENT,
      name VARCHAR(100) NOT NULL,
      email VARCHAR(100) UNIQUE,
      age INT,
      course VARCHAR(50),
      marks DOUBLE
  );
  ```
- **For Day 6 Bank Account Mini Project (`bankdb`):**
  Run the provided schema file:
  ```powershell
  mysql -u root -p < Day_5_and_Day_6\JDBCProgram_Day_6\miniProject\schema.sql
  ```

### Compile & Run JDBC Programs (PowerShell, from repository root)

```powershell
$jar = "Day_5_and_Day_6\JDBCPrograms\Lib\mysql-connector-j-26.10.0.jar"

# Day 5 Mini Project (Student Management System)
javac -d out Day_5_and_Day_6\Day_5_miniProject\*.java
java -cp "out;$jar" Day_5_and_Day_6.Day_5_miniProject.StudentDB

# Day 6 Mini Project (Bank Account Management System)
javac -d out Day_5_and_Day_6\JDBCProgram_Day_6\miniProject\*.java
java -cp "out;$jar" Day_5_and_Day_6.JDBCProgram_Day_6.miniProject.BankApp

# Day 6 Examples (e.g., TransactionAndSavepointDemo)
javac -d out Day_5_and_Day_6\JDBCProgram_Day_6\examples\*.java
java -cp "out;$jar" Day_5_and_Day_6.JDBCProgram_Day_6.examples.TransactionAndSavepointDemo
```
