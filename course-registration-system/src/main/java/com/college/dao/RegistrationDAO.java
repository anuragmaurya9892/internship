package com.college.dao;

import com.college.model.Registration;
import com.college.util.DBConnection;
import com.college.util.DataAccessException;
import com.college.util.RegistrationException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * DAO for {@code registrations} handling atomic, concurrency-safe JDBC transactions
 * for course enrollment and dropping.
 */
public class RegistrationDAO {

    /**
     * Atomically registers a student for a course using an explicit JDBC transaction:
     * <ol>
     *   <li>Locks the course row with {@code SELECT ... FOR UPDATE} to prevent concurrent seat overselling.</li>
     *   <li>Verifies the student is not already registered (preventing double registration).</li>
     *   <li>Verifies {@code available_seats > 0}.</li>
     *   <li>Decrements {@code courses.available_seats} and inserts into {@code registrations} in one transaction.</li>
     * </ol>
     *
     * @return the updated remaining available seats for the course
     * @throws RegistrationException if course does not exist, student is already enrolled, or course is full
     */
    public int registerStudentForCourse(int studentId, int courseId) throws RegistrationException {
        String lockCourseSql = "SELECT name, available_seats FROM courses WHERE id = ? FOR UPDATE";
        String duplicateCheckSql = "SELECT 1 FROM registrations WHERE student_id = ? AND course_id = ?";
        String decrementSeatSql = "UPDATE courses SET available_seats = available_seats - 1 "
                + "WHERE id = ? AND available_seats > 0";
        String insertRegSql = "INSERT INTO registrations (student_id, course_id) VALUES (?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String courseName;
                int availableSeats;

                // Step 1: Lock the target course row for concurrent safety
                try (PreparedStatement lockPs = conn.prepareStatement(lockCourseSql)) {
                    lockPs.setInt(1, courseId);
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            throw new RegistrationException("The selected course does not exist.");
                        }
                        courseName = rs.getString("name");
                        availableSeats = rs.getInt("available_seats");
                    }
                }

                // Step 2: Prevent duplicate registration
                try (PreparedStatement dupPs = conn.prepareStatement(duplicateCheckSql)) {
                    dupPs.setInt(1, studentId);
                    dupPs.setInt(2, courseId);
                    try (ResultSet rs = dupPs.executeQuery()) {
                        if (rs.next()) {
                            conn.rollback();
                            throw new RegistrationException("You are already registered for \"" + courseName + "\".");
                        }
                    }
                }

                // Step 3: Verify seat availability
                if (availableSeats <= 0) {
                    conn.rollback();
                    throw new RegistrationException("Sorry, \"" + courseName + "\" is currently full (0 seats left).");
                }

                // Step 4: Decrement seat count
                try (PreparedStatement updatePs = conn.prepareStatement(decrementSeatSql)) {
                    updatePs.setInt(1, courseId);
                    int updated = updatePs.executeUpdate();
                    if (updated != 1) {
                        conn.rollback();
                        throw new RegistrationException("No seats available for \"" + courseName + "\".");
                    }
                }

                // Step 5: Insert registration record
                try (PreparedStatement insertPs = conn.prepareStatement(insertRegSql)) {
                    insertPs.setInt(1, studentId);
                    insertPs.setInt(2, courseId);
                    insertPs.executeUpdate();
                }

                // Commit both operations atomically
                conn.commit();
                return availableSeats - 1;

            } catch (RegistrationException e) {
                throw e;
            } catch (SQLIntegrityConstraintViolationException e) {
                rollbackQuietly(conn);
                throw new RegistrationException("Duplicate registration detected. You are already enrolled in this course.", e);
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw new DataAccessException("Transaction failed during course registration: " + e.getMessage(), e);
            } finally {
                restoreAutoCommit(conn);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not establish database connection for registration.", e);
        }
    }

    /**
     * Atomically drops a student's course registration and increments {@code available_seats}.
     */
    public void dropCourse(int studentId, int courseId) throws RegistrationException {
        String deleteSql = "DELETE FROM registrations WHERE student_id = ? AND course_id = ?";
        String incrementSeatSql = "UPDATE courses SET available_seats = LEAST(total_seats, available_seats + 1) WHERE id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement deletePs = conn.prepareStatement(deleteSql)) {
                    deletePs.setInt(1, studentId);
                    deletePs.setInt(2, courseId);
                    int deleted = deletePs.executeUpdate();
                    if (deleted == 0) {
                        conn.rollback();
                        throw new RegistrationException("Registration record not found for this course.");
                    }
                }

                try (PreparedStatement updatePs = conn.prepareStatement(incrementSeatSql)) {
                    updatePs.setInt(1, courseId);
                    updatePs.executeUpdate();
                }

                conn.commit();
            } catch (RegistrationException e) {
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw new DataAccessException("Transaction failed while dropping course: " + e.getMessage(), e);
            } finally {
                restoreAutoCommit(conn);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not establish database connection to drop course.", e);
        }
    }

    public boolean isAlreadyRegistered(int studentId, int courseId) {
        String sql = "SELECT 1 FROM registrations WHERE student_id = ? AND course_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to verify existing registration", e);
        }
    }

    /**
     * Returns the set of course IDs the specified student has registered for.
     */
    public Set<Integer> findRegisteredCourseIds(int studentId) {
        String sql = "SELECT course_id FROM registrations WHERE student_id = ?";
        Set<Integer> courseIds = new HashSet<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    courseIds.add(rs.getInt("course_id"));
                }
            }
            return courseIds;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch registered course IDs for studentId=" + studentId, e);
        }
    }

    /**
     * Fetches all registrations for a single student with joined course details.
     */
    public List<Registration> findByStudentId(int studentId) {
        String sql = "SELECT r.id, r.student_id, r.course_id, r.registration_date, "
                + "s.name AS student_name, s.email AS student_email, s.mobile AS student_mobile, "
                + "c.name AS course_name, c.instructor AS course_instructor, c.duration AS course_duration "
                + "FROM registrations r "
                + "JOIN students s ON r.student_id = s.id "
                + "JOIN courses c  ON r.course_id = c.id "
                + "WHERE r.student_id = ? "
                + "ORDER BY r.registration_date DESC";
        List<Registration> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapDetailedRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch courses for studentId=" + studentId, e);
        }
    }

    /**
     * Fetches all registrations across all students and courses for Admin dashboards & reports.
     */
    public List<Registration> findAllWithDetails() {
        String sql = "SELECT r.id, r.student_id, r.course_id, r.registration_date, "
                + "s.name AS student_name, s.email AS student_email, s.mobile AS student_mobile, "
                + "c.name AS course_name, c.instructor AS course_instructor, c.duration AS course_duration "
                + "FROM registrations r "
                + "JOIN students s ON r.student_id = s.id "
                + "JOIN courses c  ON r.course_id = c.id "
                + "ORDER BY r.registration_date DESC, r.id DESC";
        List<Registration> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(mapDetailedRow(rs));
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch all registrations", e);
        }
    }

    private Registration mapDetailedRow(ResultSet rs) throws SQLException {
        Registration r = new Registration();
        r.setId(rs.getInt("id"));
        r.setStudentId(rs.getInt("student_id"));
        r.setCourseId(rs.getInt("course_id"));
        r.setRegistrationDate(rs.getTimestamp("registration_date"));
        r.setStudentName(rs.getString("student_name"));
        r.setStudentEmail(rs.getString("student_email"));
        r.setStudentMobile(rs.getString("student_mobile"));
        r.setCourseName(rs.getString("course_name"));
        r.setCourseInstructor(rs.getString("course_instructor"));
        r.setCourseDuration(rs.getString("course_duration"));
        return r;
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // Preserve original exception
        }
    }

    private void restoreAutoCommit(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Connection closes via try-with-resources
        }
    }
}
