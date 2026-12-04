package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;

/**
 * Topic 5: Transaction Management - Commit, Rollback, and Savepoints
 * Demonstrates:
 *   1. Manual transaction commit (atomic fund transfer)
 *   2. Full rollback on error
 *   3. Partial rollback using a Savepoint
 */
public class TransactionAndSavepointDemo {

    public static void main(String[] args) {
        System.out.println("===== Topic 5: Transactions, Rollback & Savepoints Demo =====");

        try (Connection conn = ExampleDBConnection.getConnection()) {
            resetDemoAccounts(conn);
            printBalances(conn, "Initial Balances");

            // 1. Successful atomic transfer (commit)
            demonstrateCommit(conn, new BigDecimal("5000.00"));
            printBalances(conn, "After Committed Transfer (5000 from Alice -> Bob)");

            // 2. Failed transfer (full rollback)
            demonstrateFullRollback(conn, new BigDecimal("2000.00"));
            printBalances(conn, "After Full Rollback (balances unchanged)");

            // 3. Partial rollback using Savepoint
            demonstrateSavepoint(conn, new BigDecimal("1000.00"));
            printBalances(conn, "After Savepoint Partial Rollback (only Alice debited 1000)");

            // Restore initial state
            resetDemoAccounts(conn);
        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
        }
    }

    private static void demonstrateCommit(Connection conn, BigDecimal amount) throws SQLException {
        System.out.println("\n--- 1. Manual Transaction Control (Commit) ---");
        conn.setAutoCommit(false); // Start transaction
        try {
            try (PreparedStatement debit = conn.prepareStatement(
                     "UPDATE demo_accounts SET balance = balance - ? WHERE id = 1");
                 PreparedStatement credit = conn.prepareStatement(
                     "UPDATE demo_accounts SET balance = balance + ? WHERE id = 2")) {

                debit.setBigDecimal(1, amount);
                debit.executeUpdate();

                credit.setBigDecimal(1, amount);
                credit.executeUpdate();
            }

            conn.commit(); // Both succeed
            System.out.println("Transaction committed successfully.");
        } catch (SQLException e) {
            conn.rollback(); // Undo everything
            System.out.println("Transaction rolled back due to error: " + e.getMessage());
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private static void demonstrateFullRollback(Connection conn, BigDecimal amount) throws SQLException {
        System.out.println("\n--- 2. Simulated Failure (Full Rollback) ---");
        conn.setAutoCommit(false);
        try {
            try (PreparedStatement debit = conn.prepareStatement(
                     "UPDATE demo_accounts SET balance = balance - ? WHERE id = 1")) {
                debit.setBigDecimal(1, amount);
                debit.executeUpdate();
                System.out.println("Step 1 executed: debited " + amount + " from account 1.");
            }

            // Simulate a failure in Step 2 (invalid SQL / table error)
            try (Statement failStmt = conn.createStatement()) {
                failStmt.executeUpdate("UPDATE non_existent_accounts SET balance = 0");
            }

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            System.out.println("Step 2 failed (" + e.getMessage() + ") -> Entire transaction rolled back!");
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private static void demonstrateSavepoint(Connection conn, BigDecimal amount) throws SQLException {
        System.out.println("\n--- 3. Savepoints (Partial Rollback) ---");
        conn.setAutoCommit(false);
        Savepoint sp1 = null;

        try {
            // Operation 1 (will be preserved even if Operation 2 fails)
            try (PreparedStatement debit = conn.prepareStatement(
                     "UPDATE demo_accounts SET balance = balance - ? WHERE id = 1")) {
                debit.setBigDecimal(1, amount);
                debit.executeUpdate();
            }
            sp1 = conn.setSavepoint("AfterDebit");
            System.out.println("Savepoint 'AfterDebit' created after debiting " + amount + " from account 1.");

            // Operation 2 (fails intentionally)
            try (Statement failStmt = conn.createStatement()) {
                failStmt.executeUpdate("UPDATE non_existent_table SET x = 1");
            }

            conn.commit();
        } catch (SQLException e) {
            if (sp1 != null) {
                conn.rollback(sp1); // Roll back only to savepoint
                conn.commit();      // Commit operations performed before the savepoint
                System.out.println("Rolled back to savepoint 'AfterDebit' and committed prior work.");
            } else {
                conn.rollback();
            }
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private static void resetDemoAccounts(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("UPDATE demo_accounts SET balance = 20000.00 WHERE id = 1");
            stmt.executeUpdate("UPDATE demo_accounts SET balance = 10000.00 WHERE id = 2");
        }
    }

    private static void printBalances(Connection conn, String heading) throws SQLException {
        System.out.println("\n[" + heading + "]");
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, holder_name, balance FROM demo_accounts ORDER BY id")) {
            while (rs.next()) {
                System.out.printf("  Account #%d (%s): %.2f%n",
                    rs.getInt("id"), rs.getString("holder_name"), rs.getBigDecimal("balance"));
            }
        }
    }
}
