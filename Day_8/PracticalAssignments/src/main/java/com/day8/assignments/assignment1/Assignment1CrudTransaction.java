package com.day8.assignments.assignment1;

import com.day8.assignments.model.Product;
import com.day8.assignments.util.AssignmentHibernateUtil;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

/**
 * Assignment 1: Hibernate CRUD Operations &amp; Transactional Stock Deduction with Rollback.
 */
public class Assignment1CrudTransaction {

    public static void main(String[] args) {
        try {
            run();
        } finally {
            AssignmentHibernateUtil.shutdown();
        }
    }

    public static void run() {
        System.out.println("\n=== ASSIGNMENT 1: Product ORM CRUD & Transaction Rollback ===");
        SessionFactory factory = AssignmentHibernateUtil.getSessionFactory();

        int laptopId;
        // 1. Insert products
        try (Session session = factory.openSession()) {
            Transaction tx = session.beginTransaction();
            Product laptop = new Product("SKU-101", "Developer Laptop", 85000.0, 5);
            laptop.setDiscountedPrice(79999.0); // @Transient
            Product keyboard = new Product("SKU-102", "Mechanical Keyboard", 4500.0, 12);
            session.persist(laptop);
            session.persist(keyboard);
            tx.commit();
            laptopId = laptop.getId();
            System.out.println("[CREATE] Saved: " + laptop + " & " + keyboard);
        }

        // 2. Successful transactional stock purchase (-2 units)
        purchaseStock(factory, laptopId, 2);

        // 3. Failing transactional stock purchase (request 10 when only 3 remain -> rollback)
        try {
            purchaseStock(factory, laptopId, 10);
        } catch (IllegalStateException ex) {
            System.out.println("[ROLLBACK VERIFIED] " + ex.getMessage());
        }

        // 4. Verify stock stayed at 3 (not corrupted)
        try (Session session = factory.openSession()) {
            Product verified = session.get(Product.class, laptopId);
            System.out.println("[VERIFY AFTER ROLLBACK] " + verified);
        }
    }

    private static void purchaseStock(SessionFactory factory, int productId, int qty) {
        Transaction tx = null;
        try (Session session = factory.openSession()) {
            tx = session.beginTransaction();
            Product product = session.get(Product.class, productId);
            if (product == null) {
                throw new IllegalArgumentException("Product not found: " + productId);
            }
            if (product.getStock() < qty) {
                throw new IllegalStateException(
                        "Insufficient stock for " + product.getName() + ": requested=" + qty + ", available=" + product.getStock());
            }
            product.setStock(product.getStock() - qty);
            session.merge(product);
            tx.commit();
            System.out.println("[PURCHASE COMMITTED] Deducted " + qty + " units -> remaining stock=" + product.getStock());
        } catch (RuntimeException e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw e;
        }
    }
}
