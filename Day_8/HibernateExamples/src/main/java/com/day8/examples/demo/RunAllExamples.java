package com.day8.examples.demo;

import com.day8.examples.config.HibernateExampleUtil;
import com.day8.examples.xmlmapping.XmlMappingDemo;

/**
 * Runs every Hibernate &amp; JPA example from Day 8 (Sections 2 through 7) in sequence.
 */
public class RunAllExamples {

    public static void main(String[] args) {
        try {
            XmlMappingDemo.run();
            BasicSessionCrudDemo.run();
            EntityRelationshipsDemo.run();
            HqlAndCriteriaDemo.run();
            JpaEntityManagerDemo.run();
            System.out.println("\n[SUCCESS] All Day 8 Hibernate & JPA Examples completed cleanly.");
        } finally {
            HibernateExampleUtil.shutdown();
        }
    }
}
