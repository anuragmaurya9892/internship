package com.college.springdata.repository;

import com.college.springdata.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Section 8: Spring Data JPA Repository Interface for {@link Course}.
 */
public interface CourseRepository extends JpaRepository<Course, Integer> {

    List<Course> findByAvailableSeatsGreaterThan(int seats);
}
