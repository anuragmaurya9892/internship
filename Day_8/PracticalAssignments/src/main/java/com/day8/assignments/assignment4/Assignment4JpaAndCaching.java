package com.day8.assignments.assignment4;

import com.day8.assignments.model.Product;
import com.day8.assignments.util.AssignmentHibernateUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.stat.Statistics;

/**
 * Assignment 4: Standard JPA EntityManager CRUD + Hibernate 2nd-Level Cache (Ehcache/JCache) Verification.
 */
public class Assignment4JpaAndCaching {

    public static void main(String[] args) {
        try {
            run();
        } finally {
            AssignmentHibernateUtil.shutdown();
        }
    }

    public static void run() {
        System.out.println("\n=== ASSIGNMENT 4: JPA EntityManager & Hibernate 2nd-Level Cache Verification ===");

        // Part A: Pure JPA EntityManager via persistence.xml ("assignmentPU")
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("assignmentPU");
        try {
            EntityManager em = emf.createEntityManager();
            em.getTransaction().begin();
            Product monitor = new Product("SKU-JPA-1", "27-inch 4K Monitor", 32000.0, 9);
            em.persist(monitor);
            em.getTransaction().commit();
            int monitorId = monitor.getId();
            em.close();

            EntityManager em2 = emf.createEntityManager();
            Product loaded = em2.find(Product.class, monitorId);
            System.out.println("[JPA EntityManager] Loaded via persistence-unit 'assignmentPU': " + loaded);
            em2.close();
        } finally {
            emf.close();
        }

        // Part B: Hibernate Second-Level Cache Hit Proof across separate Sessions
        SessionFactory factory = AssignmentHibernateUtil.getSessionFactory();
        Statistics stats = factory.getStatistics();
        stats.clear();

        int cachedProductId;
        try (Session s0 = factory.openSession()) {
            Transaction tx = s0.beginTransaction();
            Product p = new Product("SKU-CACHE-1", "USB-C Docking Station", 6500.0, 20);
            s0.persist(p);
            tx.commit();
            cachedProductId = p.getId();
        }

        // Session 1: populates L2 cache (miss -> DB load -> put)
        try (Session s1 = factory.openSession()) {
            Product p1 = s1.get(Product.class, cachedProductId);
            System.out.println("[L2 Cache - Session 1] Loaded: " + p1.getName()
                    + " | L2 hits=" + stats.getSecondLevelCacheHitCount()
                    + ", puts=" + stats.getSecondLevelCachePutCount());
        }

        // Session 2: served directly from L2 cache (0 SQL SELECT!)
        try (Session s2 = factory.openSession()) {
            Product p2 = s2.get(Product.class, cachedProductId);
            System.out.println("[L2 Cache - Session 2] Loaded: " + p2.getName()
                    + " | L2 hits=" + stats.getSecondLevelCacheHitCount()
                    + ", misses=" + stats.getSecondLevelCacheMissCount());
        }
    }
}
