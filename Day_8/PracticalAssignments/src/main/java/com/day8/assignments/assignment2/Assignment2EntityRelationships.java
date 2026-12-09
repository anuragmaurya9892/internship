package com.day8.assignments.assignment2;

import com.day8.assignments.model.Department;
import com.day8.assignments.model.Employee;
import com.day8.assignments.model.Project;
import com.day8.assignments.util.AssignmentHibernateUtil;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.List;

/**
 * Assignment 2: Bidirectional @OneToMany/@ManyToOne (Department <-> Employee)
 * and @ManyToMany (Employee <-> Project) with CascadeType &amp; JOIN FETCH.
 */
public class Assignment2EntityRelationships {

    public static void main(String[] args) {
        try {
            run();
        } finally {
            AssignmentHibernateUtil.shutdown();
        }
    }

    public static void run() {
        System.out.println("\n=== ASSIGNMENT 2: Department-Employee-Project Relationships ===");
        SessionFactory factory = AssignmentHibernateUtil.getSessionFactory();

        try (Session session = factory.openSession()) {
            Transaction tx = session.beginTransaction();

            Department eng = new Department("Engineering");
            Department data = new Department("Data Science");

            Employee e1 = new Employee("Ananya Rao", "ananya@corp.io", 95000);
            Employee e2 = new Employee("Vikram Shah", "vikram@corp.io", 88000);
            Employee e3 = new Employee("Sneha Kulkarni", "sneha@corp.io", 105000);
            Employee e4 = new Employee("Kabir Mehta", "kabir@corp.io", 76000);
            Employee e5 = new Employee("Diya Verma", "diya@corp.io", 92000);

            eng.addEmployee(e1);
            eng.addEmployee(e2);
            eng.addEmployee(e4);
            data.addEmployee(e3);
            data.addEmployee(e5);

            Project p1 = new Project("PRJ-ORM", "Hibernate Migration Platform");
            Project p2 = new Project("PRJ-AI", "Course Recommendation Engine");

            e1.assignProject(p1);
            e2.assignProject(p1);
            e3.assignProject(p2);
            e1.assignProject(p2);

            session.persist(eng);
            session.persist(data);
            tx.commit();
        }

        try (Session session = factory.openSession()) {
            List<Department> departments = session.createQuery(
                    "SELECT DISTINCT d FROM Department d LEFT JOIN FETCH d.employees ORDER BY d.name",
                    Department.class).list();

            for (Department d : departments) {
                System.out.println("Department: " + d.getName() + " (" + d.getEmployees().size() + " employees)");
                for (Employee e : d.getEmployees()) {
                    System.out.println("  - " + e.getFullName() + " ($" + e.getSalary() + ")");
                }
            }

            List<Employee> prjOrmTeam = session.createQuery(
                    "SELECT e FROM Employee e JOIN e.projects p WHERE p.code = :code ORDER BY e.fullName",
                    Employee.class)
                    .setParameter("code", "PRJ-ORM")
                    .list();
            System.out.println("Employees assigned to PRJ-ORM: " + prjOrmTeam);
        }
    }
}
