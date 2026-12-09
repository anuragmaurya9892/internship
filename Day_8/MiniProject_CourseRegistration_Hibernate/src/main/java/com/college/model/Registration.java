package com.college.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * JPA Entity mapped to {@code registrations} with {@code @ManyToOne} links to {@link Student}
 * and {@link Course}. Preserves all convenience getters so existing JSPs work unchanged.
 */
@Entity
@Table(
        name = "registrations",
        uniqueConstraints = @UniqueConstraint(name = "uq_student_course", columnNames = {"student_id", "course_id"})
)
public class Registration implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "registration_date", nullable = false, updatable = false)
    private Timestamp registrationDate;

    // Transient presentation fields hydrated from Student & Course associations
    @Transient
    private int studentId;
    @Transient
    private int courseId;
    @Transient
    private String studentName;
    @Transient
    private String studentEmail;
    @Transient
    private String studentMobile;
    @Transient
    private String courseName;
    @Transient
    private String courseInstructor;
    @Transient
    private String courseDuration;

    public Registration() {
    }

    public Registration(Student student, Course course) {
        this.student = student;
        this.course = course;
        this.registrationDate = Timestamp.from(Instant.now());
        hydrateTransientFields();
    }

    @PrePersist
    protected void onCreate() {
        if (this.registrationDate == null) {
            this.registrationDate = Timestamp.from(Instant.now());
        }
    }

    /**
     * Populates transient JSP/DTO fields while inside an active Hibernate Session
     * (after {@code JOIN FETCH}) so views never trigger {@code LazyInitializationException}.
     */
    public void hydrateTransientFields() {
        if (this.student != null) {
            this.studentId = this.student.getId();
            this.studentName = this.student.getName();
            this.studentEmail = this.student.getEmail();
            this.studentMobile = this.student.getMobile();
        }
        if (this.course != null) {
            this.courseId = this.course.getId();
            this.courseName = this.course.getName();
            this.courseInstructor = this.course.getInstructor();
            this.courseDuration = this.course.getDuration();
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public Timestamp getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(Timestamp registrationDate) {
        this.registrationDate = registrationDate;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public String getStudentMobile() {
        return studentMobile;
    }

    public void setStudentMobile(String studentMobile) {
        this.studentMobile = studentMobile;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getCourseInstructor() {
        return courseInstructor;
    }

    public void setCourseInstructor(String courseInstructor) {
        this.courseInstructor = courseInstructor;
    }

    public String getCourseDuration() {
        return courseDuration;
    }

    public void setCourseDuration(String courseDuration) {
        this.courseDuration = courseDuration;
    }
}
