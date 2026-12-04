package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Topic 6b: DAO (Data Access Object) Design Pattern
 * Encapsulates all SQL / JDBC CRUD operations for the Student entity.
 */
public class StudentDAO {

    private final Connection conn;

    public StudentDAO(Connection conn) {
        this.conn = conn;
    }

    public int addStudent(Student s) throws SQLException {
        String sql = "INSERT INTO students (name, email, age, course, marks) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, s.getName());
            pstmt.setString(2, s.getEmail());
            pstmt.setInt(3, s.getAge());
            pstmt.setString(4, s.getCourse());
            pstmt.setDouble(5, s.getMarks());
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    s.setId(generatedId);
                    return generatedId;
                }
            }
        }
        return -1;
    }

    public List<Student> getAllStudents() throws SQLException {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT id, name, email, age, course, marks FROM students ORDER BY id";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Student findById(int id) throws SQLException {
        String sql = "SELECT id, name, email, age, course, marks FROM students WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public boolean updateStudent(Student s) throws SQLException {
        String sql = "UPDATE students SET name = ?, email = ?, age = ?, course = ?, marks = ? WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, s.getName());
            pstmt.setString(2, s.getEmail());
            pstmt.setInt(3, s.getAge());
            pstmt.setString(4, s.getCourse());
            pstmt.setDouble(5, s.getMarks());
            pstmt.setInt(6, s.getId());
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean deleteStudent(int id) throws SQLException {
        String sql = "DELETE FROM students WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        return new Student(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getInt("age"),
            rs.getString("course"),
            rs.getDouble("marks")
        );
    }
}
