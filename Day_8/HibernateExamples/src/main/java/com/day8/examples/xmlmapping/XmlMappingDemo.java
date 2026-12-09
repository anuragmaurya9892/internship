package com.day8.examples.xmlmapping;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;

import java.util.List;

/**
 * Section 3 Demo: Older-style XML Mapping using {@code BookXml.hbm.xml}.
 */
public class XmlMappingDemo {

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        System.out.println("\n=== SECTION 3: XML Mapping (.hbm.xml) Demo ===");
        Configuration cfg = new Configuration().configure("hibernate-xml.cfg.xml");
        try (SessionFactory factory = cfg.buildSessionFactory();
             Session session = factory.openSession()) {

            Transaction tx = session.beginTransaction();
            BookXml b1 = new BookXml("Java Persistence with Hibernate", "Christian Bauer", 59.99);
            BookXml b2 = new BookXml("Effective Java", "Joshua Bloch", 45.00);
            session.persist(b1);
            session.persist(b2);
            tx.commit();

            List<BookXml> books = session.createQuery("FROM BookXml", BookXml.class).list();
            System.out.println("Loaded via .hbm.xml mapping (" + books.size() + " books):");
            books.forEach(b -> System.out.println("  -> " + b));
        }
    }
}
