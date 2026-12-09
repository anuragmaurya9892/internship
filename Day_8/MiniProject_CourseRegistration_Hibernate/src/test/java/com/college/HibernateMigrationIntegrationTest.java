package com.college;

import com.college.dao.CourseDAO;
import com.college.dao.PasswordResetDAO;
import com.college.dao.RegistrationDAO;
import com.college.dao.RegistrationDAO.EnrollmentResult;
import com.college.dao.StudentDAO;
import com.college.model.Course;
import com.college.model.Registration;
import com.college.model.Student;
import com.college.notification.NotificationClient;
import com.college.notification.NotificationServer;
import com.college.util.HibernateUtil;
import com.college.util.PasswordUtil;
import com.college.util.RegistrationException;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end integration test verifying every Day 8 Mini Project requirement:
 * <ol>
 *   <li>Hibernate JPA entities &amp; relationships</li>
 *   <li>Hibernate DAO layer (zero raw JDBC)</li>
 *   <li>Transactional enrollment, seat decrement, rollback on duplicate/full, and drop</li>
 *   <li>HQL queries (available courses &gt; 0, courses registered by student)</li>
 *   <li>HQL &amp; Criteria API pagination</li>
 *   <li>Hibernate Second-Level Cache (Ehcache/JCache) hit proof</li>
 *   <li>Live TCP NotificationServer delivery triggered after registration</li>
 * </ol>
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HibernateMigrationIntegrationTest {

    private static StudentDAO studentDAO;
    private static CourseDAO courseDAO;
    private static RegistrationDAO registrationDAO;
    private static PasswordResetDAO passwordResetDAO;
    private static NotificationServer notificationServer;
    private static NotificationClient notificationClient;

    private static int studentAaravId;
    private static int courseJavaId;
    private static int courseSpringId;
    private static int courseFullId;

    @BeforeAll
    static void setUpAll() throws IOException {
        HibernateUtil.rebuildForConfig("hibernate-test.cfg.xml");
        studentDAO = new StudentDAO();
        courseDAO = new CourseDAO();
        registrationDAO = new RegistrationDAO();
        passwordResetDAO = new PasswordResetDAO();

        // Start real TCP NotificationServer on an ephemeral free port (0)
        notificationServer = new NotificationServer(0);
        notificationServer.start();
        notificationClient = new NotificationClient("localhost", notificationServer.getListeningPort());

        // Seed test student and courses
        Student aarav = new Student();
        aarav.setName("Aarav Patel");
        aarav.setEmail("aarav@college.edu");
        aarav.setPassword(PasswordUtil.hashPassword("Student@123"));
        aarav.setMobile("9811223344");
        aarav.setRole(Student.ROLE_STUDENT);
        studentAaravId = studentDAO.save(aarav);

        Course javaCourse = new Course(0, "Core Java & Hibernate", "Prof. Rajesh Menon", "8 Weeks", 20, 5);
        Course springCourse = new Course(0, "Spring Boot & JPA", "Dr. Arvind Rao", "12 Weeks", 15, 10);
        Course dockerCourse = new Course(0, "Cloud & Docker", "Prof. Nikhil Joshi", "6 Weeks", 10, 4);
        Course mlFullCourse = new Course(0, "Machine Learning (Full)", "Dr. Deepa Krishnan", "12 Weeks", 2, 0);

        courseJavaId = courseDAO.save(javaCourse);
        courseSpringId = courseDAO.save(springCourse);
        courseDAO.save(dockerCourse);
        courseFullId = courseDAO.save(mlFullCourse);
    }

    @AfterAll
    static void tearDownAll() {
        if (notificationServer != null) {
            notificationServer.close();
        }
        HibernateUtil.shutdown();
    }

    @Test
    @Order(1)
    void testStudentAuthenticationAndDao() {
        Optional<Student> auth = studentDAO.authenticate("aarav@college.edu", "Student@123");
        assertTrue(auth.isPresent(), "Student should authenticate via Hibernate StudentDAO");
        assertNull(auth.get().getPassword(), "Password hash must be stripped before session storage");
        assertTrue(studentDAO.emailExists("AARAV@COLLEGE.EDU"));
    }

    @Test
    @Order(2)
    void testTransactionalEnrollmentTriggersTcpNotificationServer() throws Exception {
        Student student = studentDAO.findById(studentAaravId).orElseThrow();

        // 1. Transactional Hibernate enrollment
        EnrollmentResult result = registrationDAO.registerStudentForCourseWithDetails(studentAaravId, courseJavaId);
        assertEquals("Core Java & Hibernate", result.courseName());
        assertEquals(4, result.remainingSeats(), "Available seats should decrement from 5 to 4");

        // 2. Trigger TCP NotificationServer (same flow as EnrollServlet)
        String ack = notificationClient.notifyCourseRegistration(
                student.getName(), student.getEmail(), result.courseName(), result.remainingSeats());

        assertNotNull(ack, "NotificationServer should return ACK over TCP");
        assertTrue(ack.startsWith("ACK|DELIVERED|"), "Unexpected ACK: " + ack);

        List<String> serverLog = notificationServer.getReceivedNotifications();
        assertFalse(serverLog.isEmpty(), "NotificationServer should have recorded the registration event");
        assertTrue(serverLog.get(0).contains("EVENT=COURSE_REGISTERED"));
        assertTrue(serverLog.get(0).contains("STUDENT=Aarav Patel"));
        assertTrue(serverLog.get(0).contains("COURSE=Core Java & Hibernate"));
        assertTrue(serverLog.get(0).contains("REMAINING_SEATS=4"));

        // Enroll in second course as well for HQL tests
        registrationDAO.registerStudentForCourse(studentAaravId, courseSpringId);
    }

    @Test
    @Order(3)
    void testDuplicateAndFullCourseRollbackSafety() {
        // Duplicate enrollment must throw RegistrationException and NOT decrement seats again
        assertThrows(RegistrationException.class,
                () -> registrationDAO.registerStudentForCourse(studentAaravId, courseJavaId));
        assertEquals(4, courseDAO.findById(courseJavaId).orElseThrow().getAvailableSeats());

        // Full course must throw RegistrationException and keep seats at 0
        assertThrows(RegistrationException.class,
                () -> registrationDAO.registerStudentForCourse(studentAaravId, courseFullId));
        assertEquals(0, courseDAO.findById(courseFullId).orElseThrow().getAvailableSeats());
    }

    @Test
    @Order(4)
    void testRequiredHqlQueries() {
        // HQL Query #1: Fetch all courses with available seats > 0
        List<Course> openCourses = courseDAO.findAvailableCourses();
        assertEquals(3, openCourses.size(), "Full ML course (0 seats) must be excluded");
        assertTrue(openCourses.stream().allMatch(c -> c.getAvailableSeats() > 0));

        // HQL Query #2: Fetch all courses registered by a particular student
        List<Course> aaravCourses = registrationDAO.findCoursesRegisteredByStudent(studentAaravId);
        assertEquals(2, aaravCourses.size());

        // Detailed JOIN FETCH registrations (for JSP views)
        List<Registration> detailed = registrationDAO.findByStudentId(studentAaravId);
        assertEquals(2, detailed.size());
        assertEquals("Aarav Patel", detailed.get(0).getStudentName());
        assertNotNull(detailed.get(0).getCourseName());
    }

    @Test
    @Order(5)
    void testPaginationWithHqlAndCriteriaApi() {
        // HQL Pagination (page size 2 across 4 total courses -> 2 pages of 2)
        List<Course> hqlPage1 = courseDAO.findCoursesPaginatedHql(1, 2, false);
        List<Course> hqlPage2 = courseDAO.findCoursesPaginatedHql(2, 2, false);
        assertEquals(2, hqlPage1.size());
        assertEquals(2, hqlPage2.size());
        assertNotEquals(hqlPage1.get(0).getId(), hqlPage2.get(0).getId());

        // Criteria API Pagination + Filtering
        List<Course> criteriaPage = courseDAO.findCoursesPaginatedCriteria(
                "", "", true, "seats_desc", 1, 2);
        long openCount = courseDAO.countCoursesCriteria("", "", true);
        assertEquals(3L, openCount);
        assertEquals(2, criteriaPage.size());
        assertTrue(criteriaPage.get(0).getAvailableSeats() >= criteriaPage.get(1).getAvailableSeats());
    }

    @Test
    @Order(6)
    void testSecondLevelCacheHitsAcrossSessions() {
        Statistics stats = HibernateUtil.getSessionFactory().getStatistics();
        stats.clear();

        // First call loads from DB (or puts into L2 cache)
        Course firstLoad = courseDAO.findById(courseJavaId).orElseThrow();
        // Second call in a brand-new Session must hit Hibernate Second-Level Cache!
        Course secondLoad = courseDAO.findById(courseJavaId).orElseThrow();

        assertEquals(firstLoad.getName(), secondLoad.getName());
        assertTrue(stats.getSecondLevelCacheHitCount() > 0,
                "Expected at least 1 Hibernate 2nd-Level Cache hit, got: " + stats.getSecondLevelCacheHitCount());
    }

    @Test
    @Order(7)
    void testTransactionalCourseDropAndPasswordResetViaHibernate() throws Exception {
        // Drop Spring Boot course -> seats restore from 9 to 10
        registrationDAO.dropCourse(studentAaravId, courseSpringId);
        assertEquals(10, courseDAO.findById(courseSpringId).orElseThrow().getAvailableSeats());
        assertFalse(registrationDAO.isAlreadyRegistered(studentAaravId, courseSpringId));

        // Password reset token flow via Hibernate PasswordResetDAO
        String rawToken = PasswordUtil.generateResetToken();
        String tokenHash = PasswordUtil.sha256Hex(rawToken);
        passwordResetDAO.createToken(studentAaravId, tokenHash, 15);
        assertEquals(Optional.of("aarav@college.edu"), passwordResetDAO.findValidTokenEmail(tokenHash));

        passwordResetDAO.resetPasswordWithToken(tokenHash, PasswordUtil.hashPassword("NewPass@123"));
        assertTrue(passwordResetDAO.findValidTokenEmail(tokenHash).isEmpty(), "Token must be single-use");
        assertTrue(studentDAO.authenticate("aarav@college.edu", "NewPass@123").isPresent());
    }
}
