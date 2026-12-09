package com.college.springdata;

import com.college.springdata.model.Course;
import com.college.springdata.model.Student;
import com.college.springdata.service.StudentService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.Page;

/**
 * Section 8 Executable Demo: Demonstrates Spring Data JPA repositories with zero boilerplate DAO code.
 */
@SpringBootApplication
public class SpringDataJpaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringDataJpaApplication.class, args);
    }

    @Bean
    CommandLineRunner runDemo(StudentService service) {
        return args -> {
            System.out.println("\n=== SECTION 8: Spring Data JPA & Repository Interfaces Demo ===");

            service.registerStudent(new Student("Alice Sharma", "alice@college.edu"));
            service.registerStudent(new Student("Aarav Patel", "aarav@college.edu"));
            service.registerStudent(new Student("Priya Nair", "priya@college.edu"));

            service.addCourse(new Course("Hibernate & JPA", 12));
            service.addCourse(new Course("Spring Boot Microservices", 15));
            service.addCourse(new Course("Machine Learning (Full)", 0));
            service.addCourse(new Course("Cloud Native Docker", 8));

            System.out.println("[Derived Query - findByEmail] " + service.findByEmail("alice@college.edu"));
            System.out.println("[Derived Query - findByNameContaining('a')] " + service.searchByName("a"));
            System.out.println("[@Query JPQL - findStudentByEmail] " + service.findExactByEmailJpql("priya@college.edu"));
            System.out.println("[Derived Query - findByAvailableSeatsGreaterThan(0)]:");
            service.findAvailableCourses().forEach(c -> System.out.println("  -> " + c));

            Page<Course> page0 = service.findCoursesPage(0, 2);
            System.out.println("[Spring Data Pagination] Page 1 of " + page0.getTotalPages() + ": " + page0.getContent());
            System.out.println("[SUCCESS] Spring Data JPA Demo completed.\n");
        };
    }
}
