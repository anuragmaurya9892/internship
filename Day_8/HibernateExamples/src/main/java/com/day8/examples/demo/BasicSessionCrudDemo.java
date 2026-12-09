package com.day8.examples.demo;

import com.day8.examples.config.HibernateExampleUtil;
import com.day8.examples.model.Student;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

/**
 * Sections 2 &amp; 6 Demo: Hibernate Session, Transaction Management,
 * and Core Lifecycle Methods (persist, get, getReference, merge, remove, rollback).
 */
public class BasicSessionCrudDemo {

    public static void main(String[] args) {
        try {
            run();
        } finally {
            HibernateExampleUtil.shutdown();
        }
    }

    public static void run() {
        System.out.println("\n=== SECTIONS 2 & 6: Hibernate Session, Transaction & CRUD Demo ===");
        SessionFactory factory = HibernateExampleUtil.getSessionFactory();

        int savedStudentId;

        // 1. CREATE (persist)
        Transaction tx = null;
        try (Session session = factory.openSession()) {
            tx = session.beginTransaction();

            Student s = new Student();
            s.setName("Alice");
            s.setEmail("alice@college.edu");
            s.setTemporaryLoginOtp("948201"); // @Transient - not stored in DB

            session.persist(s);
            tx.commit();
            savedStudentId = s.getId();
            System.out.println("[CREATE] Persisted: " + s);
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            throw e;
        }

        // 2. READ (get vs getReference)
        try (Session session = factory.openSession()) {
            Student fetched = session.get(Student.class, savedStudentId);
            System.out.println("[READ - get()] Loaded eagerly: " + fetched
                    + " (notice @Transient otp is null after reload)");

            Student proxy = session.getReference(Student.class, savedStudentId);
            System.out.println("[READ - getReference()] Proxy class / name: " + proxy.getName());
        }

        // 3. UPDATE (merge detached entity)
        try (Session session = factory.openSession()) {
            tx = session.beginTransaction();
            Student detached = new Student("Alice Johnson", "alice@college.edu");
            detached.setId(savedStudentId);
            Student merged = session.merge(detached);
            tx.commit();
            System.out.println("[UPDATE - merge()] Updated entity: " + merged);
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            throw e;
        }

        // 4. ROLLBACK DEMO (unique email constraint violation)
        try (Session session = factory.openSession()) {
            tx = session.beginTransaction();
            try {
                Student duplicate = new Student("Duplicate Alice", "alice@college.edu");
                session.persist(duplicate);
                tx.commit();
            } catch (Exception expected) {
                if (tx != null && tx.isActive()) {
                    tx.rollback();
                }
                System.out.println("[ROLLBACK] Transaction safely rolled back on duplicate email: "
                        + expected.getClass().getSimpleName());
            }
        }

        // 5. DELETE (remove)
        try (Session session = factory.openSession()) {
            tx = session.beginTransaction();
            Student toDelete = session.get(Student.class, savedStudentId);
            if (toDelete != null) {
                session.remove(toDelete);
            }
            tx.commit();
            System.out.println("[DELETE - remove()] Removed student id=" + savedStudentId
                    + "; lookup now returns: " + session.get(Student.class, savedStudentId));
        }
    }
}
