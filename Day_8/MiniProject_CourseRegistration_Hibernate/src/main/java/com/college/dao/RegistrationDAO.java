package com.college.dao;

import com.college.model.Course;
import com.college.model.Registration;
import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.HibernateUtil;
import com.college.util.RegistrationException;
import jakarta.persistence.LockModeType;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Hibernate-based DAO for {@link Registration} handling atomic, concurrency-safe
 * Hibernate transactions for enrollment and course dropping (zero raw SQL).
 */
public class RegistrationDAO {

    /**
     * Result returned on successful registration so callers (like {@code EnrollServlet}
     * and the TCP {@code NotificationClient}) have both course name and updated seat count.
     */
    public record EnrollmentResult(int registrationId, String courseName, int remainingSeats) {
    }

    /**
     * Atomically registers a student for a course inside a single Hibernate {@link Transaction}:
     * <ol>
     *   <li>Locks the target {@link Course} with {@link LockModeType#PESSIMISTIC_WRITE}</li>
     *   <li>Checks via HQL that the student is not already registered</li>
     *   <li>Verifies {@code availableSeats > 0}</li>
     *   <li>Decrements {@code course.availableSeats} and persists a new {@link Registration} entity</li>
     * </ol>
     */
    public EnrollmentResult registerStudentForCourseWithDetails(int studentId, int courseId)
            throws RegistrationException {

        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            // Step 1: Lock target course row to prevent concurrent overselling
            Course course = session.find(Course.class, courseId, LockModeType.PESSIMISTIC_WRITE);
            if (course == null) {
                tx.rollback();
                throw new RegistrationException("The selected course does not exist.");
            }

            Student student = session.get(Student.class, studentId);
            if (student == null) {
                tx.rollback();
                throw new RegistrationException("Student account not found.");
            }

            // Step 2: Check for duplicate registration via HQL
            Long existing = session.createQuery(
                            "SELECT COUNT(r.id) FROM Registration r "
                                    + "WHERE r.student.id = :studentId AND r.course.id = :courseId", Long.class)
                    .setParameter("studentId", studentId)
                    .setParameter("courseId", courseId)
                    .uniqueResult();
            if (existing != null && existing > 0) {
                tx.rollback();
                throw new RegistrationException(
                        "You are already registered for \"" + course.getName() + "\".");
            }

            // Step 3: Verify seat availability
            if (course.getAvailableSeats() <= 0) {
                tx.rollback();
                throw new RegistrationException(
                        "Sorry, \"" + course.getName() + "\" is currently full (0 seats left).");
            }

            // Step 4: Decrement seat count and persist registration atomically
            course.setAvailableSeats(course.getAvailableSeats() - 1);
            Registration registration = new Registration(student, course);
            session.persist(registration);

            tx.commit();
            return new EnrollmentResult(registration.getId(), course.getName(), course.getAvailableSeats());

        } catch (RegistrationException e) {
            rollbackQuietly(tx);
            throw e;
        } catch (ConstraintViolationException e) {
            rollbackQuietly(tx);
            throw new RegistrationException(
                    "Duplicate registration detected. You are already enrolled in this course.", e);
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException(
                    "Hibernate transaction failed during course registration: " + e.getMessage(), e);
        }
    }

    /**
     * Backward-compatible wrapper matching the original JDBC DAO signature.
     */
    public int registerStudentForCourse(int studentId, int courseId) throws RegistrationException {
        return registerStudentForCourseWithDetails(studentId, courseId).remainingSeats();
    }

    /**
     * Atomically drops a student's course registration and restores {@code course.availableSeats}.
     */
    public void dropCourse(int studentId, int courseId) throws RegistrationException {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            Registration registration = session.createQuery(
                            "FROM Registration r WHERE r.student.id = :studentId AND r.course.id = :courseId",
                            Registration.class)
                    .setParameter("studentId", studentId)
                    .setParameter("courseId", courseId)
                    .uniqueResult();

            if (registration == null) {
                tx.rollback();
                throw new RegistrationException("Registration record not found for this course.");
            }

            Course course = session.find(Course.class, courseId, LockModeType.PESSIMISTIC_WRITE);
            session.remove(registration);
            if (course != null) {
                course.setAvailableSeats(Math.min(course.getTotalSeats(), course.getAvailableSeats() + 1));
            }

            tx.commit();
        } catch (RegistrationException e) {
            rollbackQuietly(tx);
            throw e;
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Hibernate transaction failed while dropping course: " + e.getMessage(), e);
        }
    }

    public boolean isAlreadyRegistered(int studentId, int courseId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                            "SELECT COUNT(r.id) FROM Registration r "
                                    + "WHERE r.student.id = :studentId AND r.course.id = :courseId", Long.class)
                    .setParameter("studentId", studentId)
                    .setParameter("courseId", courseId)
                    .uniqueResult();
            return count != null && count > 0;
        } catch (Exception e) {
            throw new DataAccessException("Failed to verify existing registration", e);
        }
    }

    /**
     * Returns the set of course IDs the specified student has registered for.
     */
    public Set<Integer> findRegisteredCourseIds(int studentId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Integer> ids = session.createQuery(
                            "SELECT r.course.id FROM Registration r WHERE r.student.id = :studentId", Integer.class)
                    .setParameter("studentId", studentId)
                    .list();
            return new HashSet<>(ids);
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch registered course IDs for studentId=" + studentId, e);
        }
    }

    /**
     * Required Day 8 HQL Query #2: Fetch all {@link Course} entities registered by a particular student.
     */
    public List<Course> findCoursesRegisteredByStudent(int studentId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "SELECT r.course FROM Registration r "
                                    + "WHERE r.student.id = :studentId "
                                    + "ORDER BY r.registrationDate DESC",
                            Course.class)
                    .setParameter("studentId", studentId)
                    .list();
        } catch (Exception e) {
            throw new DataAccessException(
                    "Failed to fetch courses registered by studentId=" + studentId + " via HQL", e);
        }
    }

    /**
     * Fetches all registrations for a single student with {@code JOIN FETCH} on Student and Course.
     */
    public List<Registration> findByStudentId(int studentId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Registration> results = session.createQuery(
                            "SELECT r FROM Registration r "
                                    + "JOIN FETCH r.student s "
                                    + "JOIN FETCH r.course c "
                                    + "WHERE s.id = :studentId "
                                    + "ORDER BY r.registrationDate DESC",
                            Registration.class)
                    .setParameter("studentId", studentId)
                    .list();
            results.forEach(Registration::hydrateTransientFields);
            return results;
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch courses for studentId=" + studentId, e);
        }
    }

    /**
     * Fetches all registrations across all students and courses for Admin dashboards &amp; reports.
     */
    public List<Registration> findAllWithDetails() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Registration> results = session.createQuery(
                            "SELECT r FROM Registration r "
                                    + "JOIN FETCH r.student "
                                    + "JOIN FETCH r.course "
                                    + "ORDER BY r.registrationDate DESC, r.id DESC",
                            Registration.class)
                    .list();
            results.forEach(Registration::hydrateTransientFields);
            return results;
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch all registrations", e);
        }
    }

    private void rollbackQuietly(Transaction tx) {
        if (tx != null && tx.isActive()) {
            try {
                tx.rollback();
            } catch (Exception ignored) {
                // Preserve original exception
            }
        }
    }
}
