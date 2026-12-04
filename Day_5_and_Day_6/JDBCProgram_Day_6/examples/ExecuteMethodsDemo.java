package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ExecuteMethodsDemo {

    public static void main(String[] args) {
        System.out.println("===== Topic 2: Executing SQL Queries & Updates Demo =====");

        try (Connection conn = ExampleDBConnection.getConnection()) {
            // 1. executeUpdate() -> INSERT / UPDATE / DELETE
            String insertSql =
                "INSERT INTO students (name, email, age, course, marks) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setString(1, "Execute Demo Student");
                insertStmt.setString(2, "execute.demo@mail.com");
                insertStmt.setInt(3, 21);
                insertStmt.setString(4, "JDBC");
                insertStmt.setDouble(5, 89.5);

                // Remove any leftover record from an earlier run before inserting
                try (PreparedStatement cleanStmt =
                         conn.prepareStatement("DELETE FROM students WHERE email = ?")) {
                    cleanStmt.setString(1, "execute.demo@mail.com");
                    cleanStmt.executeUpdate();
                }

                int rowsInserted = insertStmt.executeUpdate();
                System.out.println("[executeUpdate - INSERT] " + rowsInserted + " row(s) affected.");
            }

            // 2. executeQuery() -> SELECT
            String selectSql = "SELECT id, name, course, marks FROM students WHERE email = ?";
            try (PreparedStatement queryStmt = conn.prepareStatement(selectSql)) {
                queryStmt.setString(1, "execute.demo@mail.com");
                try (ResultSet rs = queryStmt.executeQuery()) {
                    System.out.println("\n[executeQuery - SELECT] Matching row:");
                    while (rs.next()) {
                        System.out.printf("  ID=%d | Name=%s | Course=%s | Marks=%.2f%n",
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getString("course"),
                            rs.getDouble("marks"));
                    }
                }
            }

            // 3. Generic execute() -> works with unknown SQL (SELECT or DML)
            System.out.println("\n[execute - Generic SQL]");
            runGenericSql(conn, "SELECT id, name, marks FROM students LIMIT 5");
            runGenericSql(conn, "UPDATE students SET marks = 94.0 WHERE email = 'execute.demo@mail.com'");
            runGenericSql(conn, "DELETE FROM students WHERE email = 'execute.demo@mail.com'");

        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
        }
    }

    private static void runGenericSql(Connection conn, String sql) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            boolean isResultSet = stmt.execute(sql);
            if (isResultSet) {
                try (ResultSet rs = stmt.getResultSet()) {
                    System.out.println("  Query returned a ResultSet for: " + sql);
                    while (rs.next()) {
                        System.out.printf("    ID=%d | Name=%s | Marks=%.2f%n",
                            rs.getInt("id"), rs.getString("name"), rs.getDouble("marks"));
                    }
                }
            } else {
                int updateCount = stmt.getUpdateCount();
                System.out.println("  Non-query affected " + updateCount + " row(s) for: " + sql);
            }
        }
    }
}
