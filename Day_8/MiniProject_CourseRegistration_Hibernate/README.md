# Mini Project Continuation — Student Course Registration System (Hibernate / JPA + TCP Notification Server)

Refactored version of the **Online Student Course Registration & Management System** migrating raw JDBC + manual SQL DAOs to **Hibernate 6 / Jakarta Persistence (JPA)** while preserving the **Servlet + JSP + jQuery** frontend and integrating the **TCP Notification Server** (`com.college.notification`).

---

## Project Structure

```text
MiniProject_CourseRegistration_Hibernate/
├── pom.xml                                        # WAR build: Hibernate 6, Ehcache/JCache L2 cache, MySQL 8, Jakarta Servlet/JSP/JSTL/Mail, JUnit 5 + H2
├── sql/
│   └── schema.sql                                 # MySQL 8 schema & seed data
└── src/
    ├── main/
    │   ├── java/com/college/
    │   │   ├── model/                             # JPA @Entity classes
    │   │   │   ├── Student.java                   # @Entity, @OneToMany(registrations), @Cacheable
    │   │   │   ├── Course.java                    # @Entity, @OneToMany(registrations), @Cacheable
    │   │   │   ├── Registration.java              # @Entity, @ManyToOne(student, course), unique(student_id, course_id)
    │   │   │   ├── PasswordResetToken.java        # @Entity, @ManyToOne(student)
    │   │   │   └── CourseReport.java              # Aggregated report DTO
    │   │   ├── dao/                               # Hibernate-based DAOs (Zero raw SQL)
    │   │   │   ├── GenericDAO.java
    │   │   │   ├── StudentDAO.java
    │   │   │   ├── CourseDAO.java                 # HQL available courses + HQL & Criteria API pagination + transactional update
    │   │   │   ├── RegistrationDAO.java           # Transactional enrollment/drop with PESSIMISTIC_WRITE + HQL student courses
    │   │   │   └── PasswordResetDAO.java
    │   │   ├── util/
    │   │   │   ├── HibernateUtil.java             # Thread-safe SessionFactory manager (replaces DBConnection)
    │   │   │   ├── HibernateLifecycleListener.java# Clean Tomcat shutdown hook
    │   │   │   └── (PasswordUtil, ValidationUtil, EmailUtil, DataAccessException, RegistrationException)
    │   │   ├── notification/
    │   │   │   ├── NotificationServer.java        # Multi-threaded TCP Notification Server (port 9090)
    │   │   │   └── NotificationClient.java        # TCP client triggered after successful enrollment/drop
    │   │   ├── service/CourseService.java
    │   │   ├── filter/AuthenticationFilter.java
    │   │   └── servlet/                           # All 11 Servlets preserved; EnrollServlet triggers TCP NotificationClient
    │   ├── resources/
    │   │   ├── hibernate.cfg.xml                  # MySQL 8 + Hibernate 6 + Ehcache 2nd-level cache
    │   │   ├── ehcache.xml                        # JCache / Ehcache 3 region config
    │   │   └── META-INF/persistence.xml           # JPA persistence unit ("studentPU")
    │   └── webapp/                                # Preserved JSP + CSS + jQuery frontend + web.xml
    └── test/
        ├── java/com/college/HibernateMigrationIntegrationTest.java
        └── resources/hibernate-test.cfg.xml
```

---

## Key Migration Highlights

1. **Zero Raw SQL / JDBC**: Removed `DBConnection.java` and every `PreparedStatement` / `ResultSet`; all persistence uses Hibernate `Session`, `Transaction`, HQL, and JPA Criteria API.
2. **JPA Entity Relationships**:
   - `Student (1) <-> (*) Registration (*) <-> (1) Course` (`@OneToMany(mappedBy = ...)`, `@ManyToOne`, `@JoinColumn`).
   - `Registration.hydrateTransientFields()` keeps all existing JSP EL bindings (`${reg.courseName}`, `${reg.studentEmail}`, etc.) working with zero frontend breakage.
3. **Transactional Concurrency Control**:
   - `RegistrationDAO.registerStudentForCourseWithDetails(...)` acquires `LockModeType.PESSIMISTIC_WRITE` on `Course`, prevents duplicate enrollments, checks `availableSeats > 0`, decrements seats, and persists `Registration` atomically in one Hibernate `Transaction`.
4. **HQL Queries Implemented**:
   - **Available courses (`availableSeats > 0`)**: `FROM Course c WHERE c.availableSeats > :seats ORDER BY c.id ASC` (`CourseDAO.findAvailableCourses()`).
   - **Courses registered by a particular student**: `SELECT r.course FROM Registration r WHERE r.student.id = :studentId ORDER BY r.registrationDate DESC` (`RegistrationDAO.findCoursesRegisteredByStudent(studentId)`).
5. **TCP Notification Server Integration**:
   - Start `NotificationServer` on TCP port `9090` (default).
   - Every committed enrollment in `EnrollServlet` sends `EVENT=COURSE_REGISTERED|STUDENT=...|EMAIL=...|COURSE=...|REMAINING_SEATS=...` over TCP and receives `ACK|DELIVERED|<timestamp>`.
6. **Optional Enhancements Included**:
   - **Second-Level Cache**: Configured `hibernate.cache.use_second_level_cache=true`, `hibernate.cache.use_query_cache=true`, `JCacheRegionFactory` + Ehcache 3 (`ehcache.xml`), and `@Cacheable` + `@Cache(usage = READ_WRITE)` on `Student` and `Course`.
   - **Pagination**: Implemented both HQL pagination (`CourseDAO.findCoursesPaginatedHql`) and dynamic JPA Criteria API pagination (`CourseDAO.findCoursesPaginatedCriteria` + `/courses?page=1&pageSize=4`).

---

## Build, Test & Run Commands

```powershell
# 1. Run full integration test suite (verifies Hibernate DAOs, Transactions, HQL, Pagination, L2 Cache, AND live TCP NotificationServer!)
cd Day_8\MiniProject_CourseRegistration_Hibernate
mvn test

# 2. Build WAR for Tomcat 10.1+
mvn clean package
# Output: target/CourseRegistrationHibernate.war

# 3. Start the TCP Notification Server (Terminal 1)
mvn exec:java -Dexec.mainClass="com.college.notification.NotificationServer"
```
