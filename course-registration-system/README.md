# Online Student Course Registration & Management System

A full-stack MVC college web application built with **Core Java (Collections, Streams, Generics, Lambdas)**, **JDBC (DAO + Atomic Transactions)**, **Jakarta Servlets & Filters**, **JSP + JSTL + EL**, **MySQL 8**, and **jQuery 3.7.1**.

---

## Architecture & Technology Mapping

| Layer / Module | Technologies Used | Implementation Highlights |
|---|---|---|
| **Data Handling** | Collections (`List`, `Map`, `Set`), Stream API, Generics, Lambdas, `Comparator` | `GenericDAO<T, ID>`, `CourseDAO.findAllAsMap()`, `CourseService` filtering/sorting (`filterAndSortCourses`) and `Collectors.groupingBy` reports |
| **Persistence** | JDBC, DAO Pattern, `PreparedStatement`, Explicit Transactions | `StudentDAO`, `CourseDAO`, `RegistrationDAO` with `try-with-resources`, `SELECT ... FOR UPDATE` row locking, atomic seat decrement + enrollment insert, and rollback on failure |
| **Backend** | Jakarta Servlet 6.0, `HttpSession`, `Filter`, `RequestDispatcher` | Explicit servlet & filter mappings in `WEB-INF/web.xml`; PRG (Post/Redirect/Get) with session flash messages |
| **Frontend** | JSP 3.1, JSTL 3.0 (`jakarta.tags.*`), EL | Zero Java scriptlets; shared header/footer fragments; semantic responsive tables and native `<dialog>` modals |
| **Client-Side** | jQuery 3.7.1, AJAX | Real-time form validation, live password checklist, live AJAX seat checks (`GET /api/seats`), dynamic tab transitions, and instant table search |
| **Security & Flow** | `HttpSession`, `AuthenticationFilter`, Salted SHA-256 | Role-based access control (`STUDENT` vs `ADMIN`), session regeneration on login, `Cache-Control: no-store` on protected pages, XSS escaping via `<c:out>` |

---

## Project Structure

```text
course-registration-system/
├── pom.xml
├── README.md
├── sql/
│   └── schema.sql                           # MySQL schema + constraints + seeded accounts & courses
└── src/main/
    ├── resources/
    │   └── db.properties                    # JDBC URL, username, password (env var overridable)
    ├── java/com/college/
    │   ├── model/                           # Student, Course, Registration, CourseReport
    │   ├── dao/                             # GenericDAO<T, ID>, StudentDAO, CourseDAO, RegistrationDAO
    │   ├── service/                         # CourseService (Streams, Comparator, Collectors.groupingBy)
    │   ├── servlet/                         # Login, Register, Logout, Course, Enroll, SeatAvailability (AJAX),
    │   │                                    # MyCourses, AdminDashboard, AdminCourse
    │   ├── filter/                          # AuthenticationFilter (session + role protection)
    │   └── util/                            # DBConnection, PasswordUtil, ValidationUtil, custom exceptions
    └── webapp/
        ├── index.jsp                        # Portal landing page
        ├── login.jsp                        # Student & Admin sign-in
        ├── register.jsp                     # Student sign-up
        ├── courses.jsp                      # Course catalog + Stream filters + AJAX seat check + Enroll modal
        ├── mycourses.jsp                    # Student's registered courses + transactional Drop modal
        ├── error.jsp                        # Custom 403 / 404 / 500 error page
        ├── admin/
        │   └── dashboard.jsp                # Course CRUD, Student roster, Course-wise Stream report
        ├── assets/
        │   ├── css/style.css
        │   └── js/app.js
        └── WEB-INF/
            ├── web.xml                      # Servlets, Filter, session timeout, error pages
            └── jspf/
                ├── header.jspf
                └── footer.jspf
```

---

## Prerequisites

- **JDK 17+** (tested with OpenJDK 21 LTS)
- **Apache Maven 3.8+**
- **MySQL 8.0+** (running on `localhost:3306`)
- **Apache Tomcat 10.1+** (Jakarta EE 10 / Servlet 6.0)

---

## Setup & Run Instructions

### 1. Initialize the MySQL Database

Run `sql/schema.sql` to create `course_registration_db`, all three tables (`students`, `courses`, `registrations`), constraints, and sample data:

```powershell
Get-Content sql\schema.sql -Raw | mysql -u root -proot
```

> **Database Credentials:** By default, `src/main/resources/db.properties` connects to `jdbc:mysql://localhost:3306/course_registration_db` with `root` / `root`. You can update `db.properties` or override credentials with environment variables `DB_URL`, `DB_USER`, and `DB_PASSWORD`.

### 1b. Configure SMTP Email for Forgot Password (Optional for Local Dev)

Edit `src/main/resources/mail.properties` (or set environment variables `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `MAIL_STARTTLS`, `APP_BASE_URL`):

- **Gmail SMTP**: `mail.smtp.host=smtp.gmail.com`, `mail.smtp.port=587`, `mail.smtp.starttls=true`, and a 16-character Google App Password.
- **Mailtrap Sandbox**: `mail.smtp.host=sandbox.smtp.mailtrap.io`, `mail.smtp.port=2525` (captures emails for all addresses, including seeded `@college.edu` accounts).

> If `mail.smtp.username`/`password` are left blank and `mail.dev.fallback=true`, the Forgot Password page shows a local dev preview link and logs it to Tomcat so you can test the full flow before entering SMTP credentials. Once credentials are configured, reset links are sent exclusively via SMTP.

### 2. Build the WAR Package with Maven

```powershell
mvn clean package
```

This generates `target\CourseRegistration.war`.

### 3. Deploy to Apache Tomcat 10.1+

```powershell
Copy-Item -Force target\CourseRegistration.war C:\apache-tomcat-10.1.60\webapps\
C:\apache-tomcat-10.1.60\bin\startup.bat
```

Open **<http://localhost:8080/CourseRegistration/>** in your browser.

---

## Demo Credentials

Seeded by `sql/schema.sql` (stored as salted SHA-256 hashes):

| Role | Email | Password |
|---|---|---|
| **Administrator** | `admin@college.edu` | `Admin@123` |
| **Student** | `aarav@college.edu` | `Student@123` |
| **Student** | `priya@college.edu` | `Student@123` |
| **Student** | `rohan@college.edu` | `Student@123` |
| **Student** | `meera@college.edu` | `Student@123` |

---

## Key Flows to Verify / Screenshot

1. **Landing & Auth (`index.jsp`, `register.jsp`, `login.jsp`):**
   - Test jQuery client-side validation + live password checklist on Sign Up, then log in.
2. **Available Courses (`courses.jsp`):**
   - Filter by duration (`4 Weeks`), toggle **Available Seats Only**, and sort using `Comparator`.
   - Click **Check Live Seats** to trigger the jQuery AJAX request to `GET /api/seats?courseId=...`.
   - Enroll in a course (e.g., *Cybersecurity & Web App Hardening*, which starts with 1 seat left) to verify atomic seat decrement (`1 → 0`), duplicate registration prevention, and full-course rejection (*Machine Learning Foundations*).
3. **My Courses (`mycourses.jsp`):**
   - View confirmed enrollments with timestamps and test **Drop Course** (atomically restores the seat).
4. **Admin Dashboard (`admin/dashboard.jsp`):**
   - Sign in as `admin@college.edu` to add, edit, and delete courses, view **Students & Enrollments**, and inspect the **Course-Wise Registration Report** generated using Collections + Streams.
