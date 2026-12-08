package com.college.dao;

import com.college.model.Course;
import com.college.util.DBConnection;
import com.college.util.DataAccessException;
import com.college.util.RegistrationException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DAO for {@code courses} table demonstrating CRUD via PreparedStatement, Map/List collections,
 * and transactional seat consistency on updates.
 */
public class CourseDAO implements GenericDAO<Course, Integer> {

    private static final String SELECT_COLUMNS =
            "SELECT id, name, instructor, duration, total_seats, available_seats FROM courses";

    @Override
    public Optional<Course> findById(Integer id) {
        String sql = SELECT_COLUMNS + " WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch course id=" + id, e);
        }
    }

    @Override
    public List<Course> findAll() {
        String sql = SELECT_COLUMNS + " ORDER BY id ASC";
        List<Course> courses = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                courses.add(mapRow(rs));
            }
            return courses;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch courses", e);
        }
    }

    /**
     * Loads all courses into a {@link Map} keyed by course ID for O(1) lookup.
     */
    public Map<Integer, Course> findAllAsMap() {
        Map<Integer, Course> courseMap = new LinkedHashMap<>();
        for (Course course : findAll()) {
            courseMap.put(course.getId(), course);
        }
        return courseMap;
    }

    @Override
    public int save(Course course) {
        String sql = "INSERT INTO courses (name, instructor, duration, total_seats, available_seats) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, course.getName());
            ps.setString(2, course.getInstructor());
            ps.setString(3, course.getDuration());
            ps.setInt(4, course.getTotalSeats());
            ps.setInt(5, course.getAvailableSeats());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Creating course failed; no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    course.setId(id);
                    return id;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create course: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Course course) {
        try {
            return updateCourseSafely(course);
        } catch (RegistrationException e) {
            throw new DataAccessException(e.getMessage(), e);
        }
    }

    /**
     * Transactionally updates a course while ensuring {@code total_seats} is never reduced below
     * the number of currently enrolled students and recalculating {@code available_seats}.
     */
    public boolean updateCourseSafely(Course course) throws RegistrationException {
        String countSql = "SELECT COUNT(*) AS enrolled FROM registrations WHERE course_id = ? FOR UPDATE";
        String lockCourseSql = "SELECT id FROM courses WHERE id = ? FOR UPDATE";
        String updateSql = "UPDATE courses SET name = ?, instructor = ?, duration = ?, "
                + "total_seats = ?, available_seats = ? WHERE id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement lockPs = conn.prepareStatement(lockCourseSql)) {
                    lockPs.setInt(1, course.getId());
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            throw new RegistrationException("Course no longer exists.");
                        }
                    }
                }

                int enrolledCount = 0;
                try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                    countPs.setInt(1, course.getId());
                    try (ResultSet rs = countPs.executeQuery()) {
                        if (rs.next()) {
                            enrolledCount = rs.getInt("enrolled");
                        }
                    }
                }

                if (course.getTotalSeats() < enrolledCount) {
                    conn.rollback();
                    throw new RegistrationException(
                            "Total seats (" + course.getTotalSeats() + ") cannot be less than currently enrolled students ("
                                    + enrolledCount + ").");
                }

                int recalculatedAvailable = course.getTotalSeats() - enrolledCount;
                try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                    updatePs.setString(1, course.getName());
                    updatePs.setString(2, course.getInstructor());
                    updatePs.setString(3, course.getDuration());
                    updatePs.setInt(4, course.getTotalSeats());
                    updatePs.setInt(5, recalculatedAvailable);
                    updatePs.setInt(6, course.getId());

                    boolean updated = updatePs.executeUpdate() > 0;
                    conn.commit();
                    course.setAvailableSeats(recalculatedAvailable);
                    return updated;
                }
            } catch (RegistrationException e) {
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw new DataAccessException("Failed to update course id=" + course.getId(), e);
            } finally {
                restoreAutoCommit(conn);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database connection error while updating course", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM courses WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete course id=" + id, e);
        }
    }

    private Course mapRow(ResultSet rs) throws SQLException {
        return new Course(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("instructor"),
                rs.getString("duration"),
                rs.getInt("total_seats"),
                rs.getInt("available_seats")
        );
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
            // Connection is closing via try-with-resources
        }
    }
}
