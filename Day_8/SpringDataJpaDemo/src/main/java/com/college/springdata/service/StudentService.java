package com.college.springdata.service;

import com.college.springdata.model.Course;
import com.college.springdata.model.Student;
import com.college.springdata.repository.CourseRepository;
import com.college.springdata.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Section 8: Spring Boot Service using {@link StudentRepository} and {@link CourseRepository}.
 */
@Service
public class StudentService {

    @Autowired
    private StudentRepository studentRepo;

    @Autowired
    private CourseRepository courseRepo;

    @Transactional
    public Student registerStudent(Student s) {
        return studentRepo.save(s);
    }

    @Transactional
    public Course addCourse(Course c) {
        return courseRepo.save(c);
    }

    public List<Student> findByEmail(String email) {
        return studentRepo.findByEmail(email);
    }

    public List<Student> searchByName(String fragment) {
        return studentRepo.findByNameContaining(fragment);
    }

    public Student findExactByEmailJpql(String email) {
        return studentRepo.findStudentByEmail(email);
    }

    public List<Course> findAvailableCourses() {
        return courseRepo.findByAvailableSeatsGreaterThan(0);
    }

    public Page<Course> findCoursesPage(int page, int size) {
        return courseRepo.findAll(PageRequest.of(page, size, Sort.by("name").ascending()));
    }
}
