package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Utility class for creating JDBC connections to the studentdb database
 * used by the Day 6 JDBC topic examples.
 */
public final class ExampleDBConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/studentdb";
    private static final String USER = "root";
    private static final String PASSWORD = "root";

    private ExampleDBConnection() {
        // Prevent instantiation
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Prints full details of an SQLException including any chained exceptions.
     */
    public static void printSQLException(SQLException ex) {
        SQLException current = ex;
        while (current != null) {
            System.err.println("Error Code : " + current.getErrorCode());
            System.err.println("SQL State  : " + current.getSQLState());
            System.err.println("Message    : " + current.getMessage());
            current = current.getNextException();
        }
    }
}
