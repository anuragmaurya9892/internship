package com.day8.examples.demo;

import com.day8.examples.config.HibernateExampleUtil;
import com.day8.examples.model.Course;
import com.day8.examples.model.Registration;
import com.day8.examples.model.Student;
import com.day8.examples.model.StudentProfile;
import com.day8.examples.model.Tag;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.time.LocalDate;

/**
 * Section 4 Demo: Entity Relationships
 * (@OneToOne, @OneToMany, @ManyToOne, @ManyToMany, cascading, and lazy loading).
 */
public class EntityRelationshipsDemo {

    public static void main(String[] args) {
        try {
            run();
        } finally {
            HibernateExampleUtil.shutdown();
        }
    }

    public static void run() {
        System.out.println("\n=== SECTION 4: Entity Relationships (@OneToOne, @OneToMany, @ManyToOne, @ManyToMany) ===");
        SessionFactory factory = HibernateExampleUtil.getSessionFactory();

        int studentId;
        int courseId;

        try (Session session = factory.openSession()) {
            Transaction tx = session.beginTransaction();

            // @OneToOne: Student <-> StudentProfile (saved via CascadeType.ALL)
            Student student = new Student("Aarav Patel", "aarav.rel@college.edu");
            student.attachProfile(new StudentProfile("9811223344", "Computer Science"));
            session.persist(student);

            // @ManyToMany: Course <-> Tag
            Course course = new Course("Hibernate & JPA Mastery", 15);
            course.addTag(new Tag("Java"));
            course.addTag(new Tag("ORM"));
            session.persist(course);

            // @OneToMany / @ManyToOne: Student -> Registration <- Course
            Registration registration = new Registration(student, course, LocalDate.now());
            student.getRegistrations().add(registration);
            course.getRegistrations().add(registration);
            session.persist(registration);

            tx.commit();
            studentId = student.getId();
            courseId = course.getId();
            System.out.println("Persisted graph -> studentId=" + studentId + ", courseId=" + courseId
                    + ", registrationId=" + registration.getId());
        }

        // Read back with JOIN FETCH to inspect all relationships cleanly
        try (Session session = factory.openSession()) {
            Student loadedStudent = session.createQuery(
                    "SELECT s FROM Student s LEFT JOIN FETCH s.profile LEFT JOIN FETCH s.registrations r LEFT JOIN FETCH r.course WHERE s.id = :id",
                    Student.class)
                    .setParameter("id", studentId)
                    .uniqueResult();

            Course loadedCourse = session.createQuery(
                    "SELECT c FROM Course c LEFT JOIN FETCH c.tags WHERE c.id = :id",
                    Course.class)
                    .setParameter("id", courseId)
                    .uniqueResult();

            System.out.println("Loaded Student : " + loadedStudent.getName() + " | Profile: " + loadedStudent.getProfile());
            System.out.println("Registrations  : " + loadedStudent.getRegistrations().size());
            for (Registration r : loadedStudent.getRegistrations()) {
                System.out.println("  -> Enrolled in '" + r.getCourse().getName() + "' on " + r.getRegistrationDate());
            }
            System.out.println("Course Tags    : " + loadedCourse.getTags());
        }
    }
}
