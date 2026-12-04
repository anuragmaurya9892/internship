package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Topic 6a: Batch Processing
 * Demonstrates inserting multiple rows in a single batch using
 * PreparedStatement.addBatch() and executeBatch().
 */
public class BatchProcessingDemo {

    public static void main(String[] args) {
        System.out.println("===== Topic 6a: Batch Processing Demo =====");

        String cleanupSql = "DELETE FROM students WHERE email IN (?, ?, ?)";
        String insertSql = "INSERT INTO students (name, email, age, course, marks) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = ExampleDBConnection.getConnection()) {
            // Ensure idempotent re-runs
            try (PreparedStatement clean = conn.prepareStatement(cleanupSql)) {
                clean.setString(1, "alice.batch@mail.com");
                clean.setString(2, "bob.batch@mail.com");
                clean.setString(3, "charlie.batch@mail.com");
                clean.executeUpdate();
            }

            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                pstmt.setString(1, "Alice");
                pstmt.setString(2, "alice.batch@mail.com");
                pstmt.setInt(3, 20);
                pstmt.setString(4, "Java");
                pstmt.setDouble(5, 91.0);
                pstmt.addBatch();

                pstmt.setString(1, "Bob");
                pstmt.setString(2, "bob.batch@mail.com");
                pstmt.setInt(3, 22);
                pstmt.setString(4, "DBMS");
                pstmt.setDouble(5, 86.5);
                pstmt.addBatch();

                pstmt.setString(1, "Charlie");
                pstmt.setString(2, "charlie.batch@mail.com");
                pstmt.setInt(3, 21);
                pstmt.setString(4, "Spring");
                pstmt.setDouble(5, 88.0);
                pstmt.addBatch();

                int[] results = pstmt.executeBatch();
                conn.commit();

                System.out.println("Inserted " + results.length + " records via batch.");
                System.out.println("Update counts array: " + Arrays.toString(results));
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }

            // Clean up demo rows after verifying batch insert
            try (PreparedStatement clean = conn.prepareStatement(cleanupSql)) {
                clean.setString(1, "alice.batch@mail.com");
                clean.setString(2, "bob.batch@mail.com");
                clean.setString(3, "charlie.batch@mail.com");
                int removed = clean.executeUpdate();
                System.out.println("Cleaned up " + removed + " demo batch records.");
            }
        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
        }
    }
}
