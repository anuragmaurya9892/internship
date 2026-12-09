# Day 8 — ORM, Hibernate Framework, JPA & Spring Data JPA

Complete examples (Sections 1–8), practical assignments, and the refactored **Student Course Registration System** mini-project migrated from raw JDBC to **Hibernate 6 / JPA** with **Second-Level Caching**, **HQL/Criteria Pagination**, and **TCP Notification Server** integration.

---

## Folder Structure

```text
Day_8/
├── HibernateExamples/                          # Sections 1–7: XML Mapping (.hbm.xml), Annotations, Relationships, HQL, Criteria, Session/Tx, JPA persistence.xml
├── SpringDataJpaDemo/                          # Section 8: Spring Boot + Spring Data JPA (StudentRepository, CourseRepository, @Query, Pagination)
├── PracticalAssignments/                       # 4 Hands-on ORM/JPA Assignments (CRUD + Rollback, Relationships, HQL/Criteria Pagination, JPA + L2 Cache)
└── MiniProject_CourseRegistration_Hibernate/   # Continuation: Online Student Course Registration migrated from JDBC -> Hibernate/JPA + TCP Notification Server
```

---

## Quick Run Guide

> All standalone examples, assignments, and tests run out-of-the-box using **H2 in MySQL-compatibility mode** (zero database setup required). To target local MySQL 8 instead, pass `-Ddb.mode=mysql` (for `HibernateExamples`) or deploy the Mini Project WAR to Tomcat 10.1+ with MySQL running.

### 1. Hibernate & JPA Core Examples (Sections 2–7)
```powershell
cd Day_8\HibernateExamples
mvn compile exec:java
# Or run against local MySQL 8:
# mvn compile exec:java -Ddb.mode=mysql
```
Included demos:
- `XmlMappingDemo` — Section 3 older-style XML mapping (`BookXml.hbm.xml`)
- `BasicSessionCrudDemo` — Sections 2 & 6 `SessionFactory`, `Session`, `Transaction`, `persist`, `get`, `getReference`, `merge`, `remove`, rollback
- `EntityRelationshipsDemo` — Section 4 `@OneToOne`, `@OneToMany`, `@ManyToOne`, `@ManyToMany`, `@Transient`
- `HqlAndCriteriaDemo` — Section 5 HQL `FROM Student`, parameterized `availableSeats > :seats`, `UPDATE`, `JOIN`, pagination & Criteria API
- `JpaEntityManagerDemo` — Section 7 `EntityManagerFactory`, `EntityManager`, `EntityTransaction`, `persistence.xml`

### 2. Spring Data JPA Demo (Section 8)
```powershell
cd Day_8\SpringDataJpaDemo
mvn spring-boot:run
```
Demonstrates `StudentRepository` (`findByEmail`, `findByNameContaining`, `@Query`), `CourseRepository` (`findByAvailableSeatsGreaterThan`), `@Service` + `@Autowired`, and `PageRequest` pagination.

### 3. Practical Assignments (Assignments 1–4)
```powershell
cd Day_8\PracticalAssignments
mvn compile exec:java
```
- **Assignment 1**: Product ORM CRUD & Transactional Stock Deduction Rollback
- **Assignment 2**: Bidirectional `Department (1) -> (*) Employee (*) <-> (*) Project` Relationships
- **Assignment 3**: HQL `GROUP BY`/`AVG` Analytics, Bulk `UPDATE`, and Criteria API Pagination
- **Assignment 4**: Standard JPA `EntityManager` (`assignmentPU`) + Hibernate 2nd-Level Cache Hit Proof

### 4. Mini Project Continuation (Hibernate/JPA + TCP Notification Server)
```powershell
cd Day_8\MiniProject_CourseRegistration_Hibernate
mvn test package
```
- Runs `HibernateMigrationIntegrationTest` verifying Entities, Hibernate DAOs, Transactional enrollment & rollback, both required HQL queries, HQL & Criteria pagination, Ehcache 2nd-level cache hits, and **live TCP NotificationServer delivery**.
- Builds `target/CourseRegistrationHibernate.war` ready for Tomcat 10.1+.
