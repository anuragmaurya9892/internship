package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

/**
 * Topic 6b: Usage demo for StudentDAO (Create, Read, Update, Delete).
 */
public class StudentDAODemo {

    public static void main(String[] args) {
        System.out.println("===== Topic 6b: DAO Design Pattern Demo =====");

        try (Connection conn = ExampleDBConnection.getConnection()) {
            // Clean any leftover demo email so repeated runs succeed
            try (PreparedStatement clean = conn.prepareStatement("DELETE FROM students WHERE email = ?")) {
                clean.setString(1, "david.dao@mail.com");
                clean.executeUpdate();
            }

            StudentDAO dao = new StudentDAO(conn);

            // Create
            Student david = new Student("David", "david.dao@mail.com", 23, "Java", 92.5);
            int id = dao.addStudent(david);
            System.out.println("Added student with ID: " + id);

            // Read by ID
            Student fetched = dao.findById(id);
            System.out.println("Found by ID: " + fetched);

            // Update
            fetched.setMarks(96.0);
            fetched.setCourse("Advanced Java");
            dao.updateStudent(fetched);
            System.out.println("After update: " + dao.findById(id));

            // Read all
            List<Student> students = dao.getAllStudents();
            System.out.println("Total students in table: " + students.size());

            // Delete demo row
            boolean deleted = dao.deleteStudent(id);
            System.out.println("Deleted demo student (ID=" + id + "): " + deleted);

        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
        }
    }
}
