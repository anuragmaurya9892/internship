package com.day8.examples.demo;

import com.day8.examples.model.Student;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;

import java.util.List;

/**
 * Section 7 Demo: Java Persistence API (JPA) using {@link EntityManagerFactory},
 * {@link EntityManager}, {@link EntityTransaction}, and {@code META-INF/persistence.xml}.
 */
public class JpaEntityManagerDemo {

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        System.out.println("\n=== SECTION 7: JPA (EntityManagerFactory / EntityManager / EntityTransaction) Demo ===");
        String mode = System.getProperty("db.mode", "h2").trim().toLowerCase();
        String puName = "mysql".equals(mode) ? "studentPU" : "studentPU-h2";
        System.out.println("[JPA] Using persistence-unit: " + puName);

        EntityManagerFactory emf = Persistence.createEntityManagerFactory(puName);
        try {
            // 1. Persist via EntityManager
            EntityManager em = emf.createEntityManager();
            int generatedId;
            try {
                EntityTransaction tx = em.getTransaction();
                tx.begin();
                Student student = new Student("Meera Iyer (JPA)", "meera.jpa@college.edu");
                em.persist(student);
                tx.commit();
                generatedId = student.getId();
                System.out.println("[JPA persist] Saved: " + student);
            } finally {
                em.close();
            }

            // 2. Find & JPQL query in a new EntityManager
            EntityManager em2 = emf.createEntityManager();
            try {
                Student found = em2.find(Student.class, generatedId);
                System.out.println("[JPA find] Retrieved: " + found);

                List<Student> all = em2.createQuery("SELECT s FROM Student s ORDER BY s.name", Student.class)
                        .getResultList();
                System.out.println("[JPQL] All students in JPA unit (" + all.size() + "): " + all);
            } finally {
                em2.close();
            }
        } finally {
            emf.close();
        }
    }
}
