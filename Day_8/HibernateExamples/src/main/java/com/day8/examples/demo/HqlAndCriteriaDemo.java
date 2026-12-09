package com.day8.examples.demo;

import com.day8.examples.config.HibernateExampleUtil;
import com.day8.examples.model.Course;
import com.day8.examples.model.Registration;
import com.day8.examples.model.Student;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.MutationQuery;
import org.hibernate.query.Query;

import java.time.LocalDate;
import java.util.List;

/**
 * Section 5 Demo: Hibernate Query Language (HQL) + Criteria API + Pagination.
 * Covers every HQL snippet in the Day 8 PDF:
 *  - Select all ("FROM Student")
 *  - Parameterized query ("FROM Course c WHERE c.availableSeats > :seats")
 *  - Bulk HQL Update ("UPDATE Course SET availableSeats = availableSeats - 1 WHERE id = :id")
 *  - Join query (courses registered by a particular student)
 *  - HQL Pagination and JPA Criteria API
 */
public class HqlAndCriteriaDemo {

    public static void main(String[] args) {
        try {
            run();
        } finally {
            HibernateExampleUtil.shutdown();
        }
    }

    public static void run() {
        System.out.println("\n=== SECTION 5: HQL, Bulk Update, Pagination & Criteria API Demo ===");
        SessionFactory factory = HibernateExampleUtil.getSessionFactory();

        int targetCourseId;
        int studentId;

        // Seed sample data
        try (Session session = factory.openSession()) {
            Transaction tx = session.beginTransaction();

            Student s1 = new Student("Priya Nair", "priya.hql@college.edu");
            Student s2 = new Student("Rohan Deshmukh", "rohan.hql@college.edu");
            session.persist(s1);
            session.persist(s2);

            Course c1 = new Course("Core Java & Streams", 20);
            Course c2 = new Course("Spring Boot & JPA", 10);
            Course c3 = new Course("Machine Learning (Full)", 0);
            Course c4 = new Course("Docker & Cloud", 8);
            session.persist(c1);
            session.persist(c2);
            session.persist(c3);
            session.persist(c4);

            session.persist(new Registration(s1, c1, LocalDate.now()));
            session.persist(new Registration(s1, c2, LocalDate.now()));

            tx.commit();
            targetCourseId = c1.getId();
            studentId = s1.getId();
        }

        try (Session session = factory.openSession()) {
            // 1. Select All (PDF Section 5)
            Query<Student> allStudentsQuery = session.createQuery("FROM Student", Student.class);
            List<Student> students = allStudentsQuery.list();
            System.out.println("[HQL Select All] Total students: " + students.size());
            students.forEach(s -> System.out.println("  -> " + s));

            // 2. With Named Parameter (PDF Section 5)
            Query<Course> availableQuery = session.createQuery(
                    "FROM Course c WHERE c.availableSeats > :seats ORDER BY c.availableSeats DESC", Course.class);
            availableQuery.setParameter("seats", 0);
            List<Course> available = availableQuery.list();
            System.out.println("[HQL Parameterized] Courses with availableSeats > 0 (" + available.size() + "):");
            available.forEach(c -> System.out.println("  -> " + c));

            // 3. HQL Join: Courses registered by a particular student
            List<Course> registeredByStudent = session.createQuery(
                    "SELECT r.course FROM Registration r WHERE r.student.id = :studentId", Course.class)
                    .setParameter("studentId", studentId)
                    .list();
            System.out.println("[HQL Join] Courses registered by studentId=" + studentId + ":");
            registeredByStudent.forEach(c -> System.out.println("  -> " + c.getName()));

            // 4. HQL Update (PDF Section 5)
            Transaction tx = session.beginTransaction();
            MutationQuery update = session.createMutationQuery(
                    "UPDATE Course SET availableSeats = availableSeats - 1 WHERE id = :id");
            update.setParameter("id", targetCourseId);
            int rowsUpdated = update.executeUpdate();
            tx.commit();

            session.clear(); // Refresh persistence context after bulk HQL update
            Course updatedCourse = session.get(Course.class, targetCourseId);
            System.out.println("[HQL Update] Rows updated=" + rowsUpdated
                    + " -> " + updatedCourse.getName() + " now has " + updatedCourse.getAvailableSeats() + " seats.");

            // 5. HQL Pagination
            List<Course> page1 = session.createQuery("FROM Course c ORDER BY c.name ASC", Course.class)
                    .setFirstResult(0)
                    .setMaxResults(2)
                    .list();
            System.out.println("[HQL Pagination] Page 1 (size 2): " + page1);

            // 6. JPA Criteria API (type-safe query)
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<Course> cq = cb.createQuery(Course.class);
            Root<Course> root = cq.from(Course.class);
            cq.select(root)
                    .where(cb.greaterThan(root.get("availableSeats"), 5))
                    .orderBy(cb.asc(root.get("name")));

            List<Course> criteriaResults = session.createQuery(cq).getResultList();
            System.out.println("[Criteria API] Courses with > 5 seats (" + criteriaResults.size() + "): "
                    + criteriaResults);
        }
    }
}
