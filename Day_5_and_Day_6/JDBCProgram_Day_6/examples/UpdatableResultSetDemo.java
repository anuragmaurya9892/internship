package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Topic 3: Updatable Result Sets
 * Demonstrates inserting, updating, and deleting rows directly through a
 * scrollable and updatable ResultSet (TYPE_SCROLL_INSENSITIVE, CONCUR_UPDATABLE).
 */
public class UpdatableResultSetDemo {

    public static void main(String[] args) {
        System.out.println("===== Topic 3: Updatable ResultSet Demo =====");

        // Note: Primary key column (id) MUST be included in the SELECT query.
        String selectSql = "SELECT id, name, email, age, course, marks FROM students";

        try (Connection conn = ExampleDBConnection.getConnection();
             Statement stmt = conn.createStatement(
                 ResultSet.TYPE_SCROLL_INSENSITIVE,
                 ResultSet.CONCUR_UPDATABLE);
             ResultSet rs = stmt.executeQuery(selectSql)) {

            // 1. Insert a new row via ResultSet
            System.out.println("\n1) Inserting a new row via ResultSet...");
            rs.moveToInsertRow();
            rs.updateString("name", "New Student");
            rs.updateString("email", "updatable.rs.demo@mail.com");
            rs.updateInt("age", 21);
            rs.updateString("course", "Java JDBC");
            rs.updateDouble("marks", 88.0);
            rs.insertRow();
            rs.moveToCurrentRow();
            System.out.println("   Inserted 'New Student' with marks = 88.0.");

        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
            return;
        }

        // Re-query to scroll, update, and delete the newly inserted demo row
        try (Connection conn = ExampleDBConnection.getConnection();
             Statement stmt = conn.createStatement(
                 ResultSet.TYPE_SCROLL_INSENSITIVE,
                 ResultSet.CONCUR_UPDATABLE);
             ResultSet rs = stmt.executeQuery(selectSql)) {

            int demoRowNumber = -1;
            int demoId = -1;

            // 2. Update the row via ResultSet
            System.out.println("\n2) Updating row via ResultSet...");
            while (rs.next()) {
                if ("updatable.rs.demo@mail.com".equals(rs.getString("email"))) {
                    demoId = rs.getInt("id");
                    demoRowNumber = rs.getRow();
                    rs.updateDouble("marks", 95.5);
                    rs.updateRow(); // Commit change to database
                    System.out.printf("   Updated ID=%d ('%s') marks from 88.0 -> %.1f%n",
                        demoId, rs.getString("name"), rs.getDouble("marks"));
                    break;
                }
            }

            // 3. Delete the row via ResultSet using absolute() positioning
            if (demoRowNumber > 0) {
                System.out.println("\n3) Deleting the demo row via ResultSet.absolute(" + demoRowNumber + ")...");
                if (rs.absolute(demoRowNumber)) {
                    System.out.println("   Positioned at row " + rs.getRow()
                        + " (ID=" + rs.getInt("id") + ", Name=" + rs.getString("name") + ")");
                    rs.deleteRow();
                    System.out.println("   Deleted demo row cleanly.");
                }
            }

        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
        }
    }
}
