package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.Statement;

public class ExceptionAndWarningDemo {

    public static void main(String[] args) {
        System.out.println("===== Topic 4: SQLException & SQLWarning Demo =====");

        // Part 1: Demonstrating SQLException details and exception chaining
        System.out.println("\n1) Triggering an intentional SQLException (querying a non-existent table):");
        try (Connection conn = ExampleDBConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.executeQuery("SELECT * FROM non_existent_table_xyz");

        } catch (SQLException e) {
            System.out.println("Caught SQLException:");
            System.out.println("  Error Code : " + e.getErrorCode());
            System.out.println("  SQL State  : " + e.getSQLState());
            System.out.println("  Message    : " + e.getMessage());

            // Walk chained exceptions if any exist
            SQLException next = e.getNextException();
            int chainIndex = 1;
            while (next != null) {
                System.out.println("  Chained Exception #" + chainIndex + ": " + next.getMessage());
                next = next.getNextException();
                chainIndex++;
            }
        }

        // Part 2: Demonstrating SQLWarning (non-fatal database warnings)
        System.out.println("\n2) Triggering and inspecting a non-fatal SQLWarning (division by zero in MySQL):");
        try (Connection conn = ExampleDBConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Division by zero in MySQL returns NULL and generates a non-fatal SQLWarning
            try (ResultSet rs = stmt.executeQuery("SELECT 1 / 0 AS div_result")) {
                if (rs.next()) {
                    System.out.println("  Query returned: " + rs.getObject("div_result"));
                }
            }

            SQLWarning warning = stmt.getWarnings();
            if (warning == null) {
                System.out.println("  No SQLWarnings reported by driver.");
            }
            while (warning != null) {
                System.out.println("  Warning Error Code : " + warning.getErrorCode());
                System.out.println("  Warning SQL State  : " + warning.getSQLState());
                System.out.println("  Warning Message    : " + warning.getMessage());
                warning = warning.getNextWarning();
            }

            stmt.clearWarnings();
            System.out.println("  Cleared warnings (after clearWarnings: " + stmt.getWarnings() + ").");

        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
        }
    }
}
