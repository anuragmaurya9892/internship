package com.day8.assignments.assignment3;

import com.day8.assignments.model.Employee;
import com.day8.assignments.util.AssignmentHibernateUtil;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.List;

/**
 * Assignment 3: HQL Aggregations (GROUP BY / AVG), Bulk HQL UPDATE,
 * HQL Pagination, and Type-Safe Criteria API Queries.
 */
public class Assignment3HqlAndPagination {

    public static void main(String[] args) {
        try {
            run();
        } finally {
            AssignmentHibernateUtil.shutdown();
        }
    }

    public static void run() {
        System.out.println("\n=== ASSIGNMENT 3: HQL Analytics, Bulk Update & Criteria Pagination ===");
        SessionFactory factory = AssignmentHibernateUtil.getSessionFactory();

        try (Session session = factory.openSession()) {
            // 1. HQL Aggregation: Average salary and headcount per department
            List<Object[]> deptStats = session.createQuery(
                    "SELECT e.department.name, COUNT(e), AVG(e.salary) "
                            + "FROM Employee e GROUP BY e.department.name ORDER BY AVG(e.salary) DESC",
                    Object[].class).list();

            System.out.println("[HQL GROUP BY] Department Salary Summary:");
            for (Object[] row : deptStats) {
                System.out.printf("  -> %-15s | Count: %d | Avg Salary: %.2f%n", row[0], row[1], row[2]);
            }

            // 2. Bulk HQL Update: 10% raise for Engineering department
            Transaction tx = session.beginTransaction();
            int raised = session.createMutationQuery(
                    "UPDATE Employee e SET e.salary = e.salary * 1.10 "
                            + "WHERE e.department.id IN (SELECT d.id FROM Department d WHERE d.name = :dept)")
                    .setParameter("dept", "Engineering")
                    .executeUpdate();
            tx.commit();
            session.clear();
            System.out.println("[HQL Bulk UPDATE] Applied 10% raise to " + raised + " Engineering employees.");

            // 3. Criteria API with Pagination (2 employees per page, sorted by salary DESC)
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<Employee> cq = cb.createQuery(Employee.class);
            Root<Employee> root = cq.from(Employee.class);
            cq.select(root).orderBy(cb.desc(root.get("salary")));

            int pageSize = 2;
            long total = session.createQuery("SELECT COUNT(e) FROM Employee e", Long.class).uniqueResult();
            int totalPages = (int) Math.ceil((double) total / pageSize);

            System.out.println("[Criteria API Pagination] Total employees=" + total + ", pages=" + totalPages);
            for (int page = 0; page < totalPages; page++) {
                List<Employee> slice = session.createQuery(cq)
                        .setFirstResult(page * pageSize)
                        .setMaxResults(pageSize)
                        .getResultList();
                System.out.println("  Page " + (page + 1) + ": " + slice);
            }
        }
    }
}
