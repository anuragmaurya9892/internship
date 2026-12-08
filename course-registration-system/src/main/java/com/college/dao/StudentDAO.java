package com.college.dao;

import com.college.model.Student;
import com.college.util.DBConnection;
import com.college.util.DataAccessException;
import com.college.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO for {@code students} table using PreparedStatement and try-with-resources.
 */
public class StudentDAO implements GenericDAO<Student, Integer> {

    private static final String SELECT_COLUMNS =
            "SELECT id, name, email, password, mobile, role, created_at FROM students";

    @Override
    public Optional<Student> findById(Integer id) {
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
            throw new DataAccessException("Failed to fetch student by id=" + id, e);
        }
    }

    public Optional<Student> findByEmail(String email) {
        String sql = SELECT_COLUMNS + " WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch student by email", e);
        }
    }

    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM students WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check email existence", e);
        }
    }

    /**
     * Authenticates a user by email and raw password against the salted SHA-256 hash stored in DB.
     */
    public Optional<Student> authenticate(String email, String rawPassword) {
        Optional<Student> candidate = findByEmail(email);
        if (candidate.isPresent() && PasswordUtil.verifyPassword(rawPassword, candidate.get().getPassword())) {
            Student user = candidate.get();
            user.setPassword(null); // Never keep password hash in session
            return Optional.of(user);
        }
        return Optional.empty();
    }

    @Override
    public List<Student> findAll() {
        String sql = SELECT_COLUMNS + " ORDER BY name ASC";
        List<Student> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Student s = mapRow(rs);
                s.setPassword(null);
                list.add(s);
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list all students", e);
        }
    }

    /**
     * Returns only users with role STUDENT (excluding ADMIN accounts) for admin reports.
     */
    public List<Student> findAllStudentsOnly() {
        String sql = SELECT_COLUMNS + " WHERE role = 'STUDENT' ORDER BY name ASC";
        List<Student> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Student s = mapRow(rs);
                s.setPassword(null);
                list.add(s);
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list registered students", e);
        }
    }

    @Override
    public int save(Student student) {
        String sql = "INSERT INTO students (name, email, password, mobile, role) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, student.getName());
            ps.setString(2, student.getEmail().toLowerCase());
            ps.setString(3, student.getPassword());
            ps.setString(4, student.getMobile());
            ps.setString(5, student.getRole() == null ? Student.ROLE_STUDENT : student.getRole());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Inserting student failed; no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    student.setId(generatedId);
                    return generatedId;
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to register student: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Student student) {
        String sql = "UPDATE students SET name = ?, mobile = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, student.getName());
            ps.setString(2, student.getMobile());
            ps.setInt(3, student.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update student id=" + student.getId(), e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM students WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete student id=" + id, e);
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setId(rs.getInt("id"));
        s.setName(rs.getString("name"));
        s.setEmail(rs.getString("email"));
        s.setPassword(rs.getString("password"));
        s.setMobile(rs.getString("mobile"));
        s.setRole(rs.getString("role"));
        s.setCreatedAt(rs.getTimestamp("created_at"));
        return s;
    }
}
