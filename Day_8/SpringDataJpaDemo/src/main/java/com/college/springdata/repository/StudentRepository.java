package com.college.springdata.repository;

import com.college.springdata.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Section 8: Spring Data JPA Repository Interface for {@link Student}.
 */
public interface StudentRepository extends JpaRepository<Student, Integer> {

    List<Student> findByEmail(String email);

    List<Student> findByNameContaining(String name);

    @Query("SELECT s FROM Student s WHERE s.email = ?1")
    Student findStudentByEmail(String email);
}
