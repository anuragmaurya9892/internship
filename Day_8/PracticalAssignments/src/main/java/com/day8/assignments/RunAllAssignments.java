package com.day8.assignments;

import com.day8.assignments.assignment1.Assignment1CrudTransaction;
import com.day8.assignments.assignment2.Assignment2EntityRelationships;
import com.day8.assignments.assignment3.Assignment3HqlAndPagination;
import com.day8.assignments.assignment4.Assignment4JpaAndCaching;
import com.day8.assignments.util.AssignmentHibernateUtil;

/**
 * Executes all 4 Day 8 Practical Assignments in sequence.
 */
public class RunAllAssignments {

    public static void main(String[] args) {
        try {
            Assignment1CrudTransaction.run();
            Assignment2EntityRelationships.run();
            Assignment3HqlAndPagination.run();
            Assignment4JpaAndCaching.run();
            System.out.println("\n[SUCCESS] All 4 Day 8 Practical Assignments completed cleanly.");
        } finally {
            AssignmentHibernateUtil.shutdown();
        }
    }
}
