package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Utility class for creating JDBC connections to the MySQL bankdb database.
 */
public final class DBConnection {

    // Update URL, username, or password if your MySQL configuration differs
    private static final String URL = "jdbc:mysql://localhost:3306/bankdb";
    private static final String USER = "root";
    private static final String PASSWORD = "root";

    private DBConnection() {
        // Prevent instantiation
    }

    /**
     * Opens and returns a new JDBC Connection.
     * Callers must close it using try-with-resources.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
