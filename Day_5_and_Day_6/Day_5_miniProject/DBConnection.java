package Day_5_and_Day_6.Day_5_miniProject;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Utility class for creating JDBC connections to the MySQL student database.
 */
public final class DBConnection {

    // Update the database name, username, or password here if your MySQL setup differs
    private static final String URL = "jdbc:mysql://localhost:3306/studentdb";
    private static final String USER = "root";
    private static final String PASSWORD = "root";

    private DBConnection() {
        // Prevent instantiation of utility class
    }

    /**
     * Opens and returns a new JDBC Connection.
     * Callers should manage the returned connection with try-with-resources.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
