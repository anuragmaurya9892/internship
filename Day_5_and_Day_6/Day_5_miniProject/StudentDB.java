package Day_5_and_Day_6.Day_5_miniProject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Pattern;

/**
 * Console-based, menu-driven Student Management System using JDBC.
 * Demonstrates PreparedStatement, ResultSet, ResultSetMetaData,
 * try-with-resources, input validation, and structured SQLException handling.
 */
public class StudentDB {

    private static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("       STUDENT MANAGEMENT SYSTEM (JDBC)             ");
        System.out.println("====================================================");

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMainMenu();
                int choice = readIntInRange(scanner, "Enter your choice (1-7): ", 1, 7);

                switch (choice) {
                    case 1 -> addStudent(scanner);
                    case 2 -> viewAllStudents();
                    case 3 -> searchStudent(scanner);
                    case 4 -> updateStudent(scanner);
                    case 5 -> deleteStudent(scanner);
                    case 6 -> displayTableMetadata();
                    case 7 -> {
                        System.out.println("\nExiting Student Management System. Goodbye!");
                        running = false;
                    }
                    default -> System.out.println("[ERROR] Invalid option.");
                }
            }
        }
    }

    private static void printMainMenu() {
        System.out.println("\n-------------------- MAIN MENU ---------------------");
        System.out.println("1. Add New Student");
        System.out.println("2. View All Students");
        System.out.println("3. Search Student by ID or Name");
        System.out.println("4. Update Student Details");
        System.out.println("5. Delete Student");
        System.out.println("6. Display Table Metadata (ResultSetMetaData)");
        System.out.println("7. Exit");
        System.out.println("----------------------------------------------------");
    }

    // -------------------------------------------------------------------------
    // 1. CREATE - Add New Student
    // -------------------------------------------------------------------------
    private static void addStudent(Scanner scanner) {
        System.out.println("\n--- Add New Student ---");
        String name = readNonEmptyString(scanner, "Enter Name          : ", 100);
        String email = readValidEmail(scanner, "Enter Email         : ");
        int age = readValidAge(scanner, "Enter Age (1-120)   : ");
        String course = readNonEmptyString(scanner, "Enter Course        : ", 50);
        double marks = readValidMarks(scanner, "Enter Marks (0-100) : ");

        String sql = "INSERT INTO students (name, email, age, course, marks) VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setInt(3, age);
            ps.setString(4, course);
            ps.setDouble(5, marks);

            int rowsAffected = ps.executeUpdate();
            if (rowsAffected > 0) {
                try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        int newId = generatedKeys.getInt(1);
                        System.out.println("[SUCCESS] Student added successfully! Assigned ID: " + newId);
                    } else {
                        System.out.println("[SUCCESS] Student added successfully!");
                    }
                }
            } else {
                System.out.println("[ERROR] Failed to add student record.");
            }
        } catch (SQLException e) {
            handleSqlException("adding student", e);
        }
    }

    // -------------------------------------------------------------------------
    // 2. READ - View All Students (Dynamic Headers via ResultSetMetaData)
    // -------------------------------------------------------------------------
    private static void viewAllStudents() {
        System.out.println("\n--- All Student Records ---");
        String sql = "SELECT id, name, email, age, course, marks FROM students ORDER BY id ASC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            printResultSetTable(rs);
        } catch (SQLException e) {
            handleSqlException("retrieving students", e);
        }
    }

    // -------------------------------------------------------------------------
    // 3. READ - Search Student by ID or Name
    // -------------------------------------------------------------------------
    private static void searchStudent(Scanner scanner) {
        System.out.println("\n--- Search Student ---");
        System.out.println("1. Search by Student ID");
        System.out.println("2. Search by Student Name");
        int option = readIntInRange(scanner, "Choose search method (1-2): ", 1, 2);

        if (option == 1) {
            int id = readPositiveInt(scanner, "Enter Student ID: ");
            String sql = "SELECT id, name, email, age, course, marks FROM students WHERE id = ?";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    printResultSetTable(rs);
                }
            } catch (SQLException e) {
                handleSqlException("searching student by ID", e);
            }
        } else {
            String keyword = readNonEmptyString(scanner, "Enter Name (or part of name): ", 100);
            String sql = "SELECT id, name, email, age, course, marks FROM students "
                       + "WHERE LOWER(name) LIKE LOWER(?) ORDER BY id ASC";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, "%" + keyword + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    printResultSetTable(rs);
                }
            } catch (SQLException e) {
                handleSqlException("searching student by name", e);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 4. UPDATE - Update Student Details
    // -------------------------------------------------------------------------
    private static void updateStudent(Scanner scanner) {
        System.out.println("\n--- Update Student Details ---");
        int id = readPositiveInt(scanner, "Enter Student ID to update: ");

        if (!displayStudentById(id)) {
            return;
        }

        System.out.println("\nWhat would you like to update?");
        System.out.println("1. Update Marks");
        System.out.println("2. Update Course");
        System.out.println("3. Update Age");
        System.out.println("4. Update Email");
        System.out.println("5. Update Name");
        System.out.println("6. Update All Details");
        System.out.println("7. Cancel");

        int option = readIntInRange(scanner, "Enter your choice (1-7): ", 1, 7);
        if (option == 7) {
            System.out.println("[INFO] Update cancelled.");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            int rowsAffected = 0;

            switch (option) {
                case 1 -> {
                    double marks = readValidMarks(scanner, "Enter New Marks (0-100): ");
                    String sql = "UPDATE students SET marks = ? WHERE id = ?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setDouble(1, marks);
                        ps.setInt(2, id);
                        rowsAffected = ps.executeUpdate();
                    }
                }
                case 2 -> {
                    String course = readNonEmptyString(scanner, "Enter New Course: ", 50);
                    String sql = "UPDATE students SET course = ? WHERE id = ?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, course);
                        ps.setInt(2, id);
                        rowsAffected = ps.executeUpdate();
                    }
                }
                case 3 -> {
                    int age = readValidAge(scanner, "Enter New Age (1-120): ");
                    String sql = "UPDATE students SET age = ? WHERE id = ?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setInt(1, age);
                        ps.setInt(2, id);
                        rowsAffected = ps.executeUpdate();
                    }
                }
                case 4 -> {
                    String email = readValidEmail(scanner, "Enter New Email: ");
                    String sql = "UPDATE students SET email = ? WHERE id = ?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, email);
                        ps.setInt(2, id);
                        rowsAffected = ps.executeUpdate();
                    }
                }
                case 5 -> {
                    String name = readNonEmptyString(scanner, "Enter New Name: ", 100);
                    String sql = "UPDATE students SET name = ? WHERE id = ?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, name);
                        ps.setInt(2, id);
                        rowsAffected = ps.executeUpdate();
                    }
                }
                case 6 -> {
                    String name = readNonEmptyString(scanner, "Enter New Name          : ", 100);
                    String email = readValidEmail(scanner, "Enter New Email         : ");
                    int age = readValidAge(scanner, "Enter New Age (1-120)   : ");
                    String course = readNonEmptyString(scanner, "Enter New Course        : ", 50);
                    double marks = readValidMarks(scanner, "Enter New Marks (0-100) : ");

                    String sql = "UPDATE students SET name = ?, email = ?, age = ?, course = ?, marks = ? "
                               + "WHERE id = ?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, name);
                        ps.setString(2, email);
                        ps.setInt(3, age);
                        ps.setString(4, course);
                        ps.setDouble(5, marks);
                        ps.setInt(6, id);
                        rowsAffected = ps.executeUpdate();
                    }
                }
                default -> {
                    System.out.println("[ERROR] Invalid update option.");
                    return;
                }
            }

            if (rowsAffected > 0) {
                System.out.println("[SUCCESS] Student record (ID: " + id + ") updated successfully!");
            } else {
                System.out.println("[ERROR] No student found with ID: " + id);
            }
        } catch (SQLException e) {
            handleSqlException("updating student", e);
        }
    }

    // -------------------------------------------------------------------------
    // 5. DELETE - Delete Student
    // -------------------------------------------------------------------------
    private static void deleteStudent(Scanner scanner) {
        System.out.println("\n--- Delete Student ---");
        int id = readPositiveInt(scanner, "Enter Student ID to delete: ");

        if (!displayStudentById(id)) {
            return;
        }

        System.out.print("Are you sure you want to delete this student? (y/n): ");
        String confirm = scanner.nextLine().trim();
        if (!confirm.equalsIgnoreCase("y") && !confirm.equalsIgnoreCase("yes")) {
            System.out.println("[INFO] Deletion cancelled.");
            return;
        }

        String sql = "DELETE FROM students WHERE id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            int rowsAffected = ps.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("[SUCCESS] Student record (ID: " + id + ") deleted successfully!");
            } else {
                System.out.println("[ERROR] No student found with ID: " + id);
            }
        } catch (SQLException e) {
            handleSqlException("deleting student", e);
        }
    }

    // -------------------------------------------------------------------------
    // 6. METADATA - Display Table Metadata using ResultSetMetaData
    // -------------------------------------------------------------------------
    private static void displayTableMetadata() {
        System.out.println("\n--- Students Table Metadata ---");
        String sql = "SELECT * FROM students WHERE 1 = 0";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();

            System.out.println("Table Name    : " + (columnCount > 0 ? meta.getTableName(1) : "students"));
            System.out.println("Total Columns : " + columnCount);

            String border = "+-----+------------------+------------------+------+----------+----------------+";
            System.out.println(border);
            System.out.printf("| %-3s | %-16s | %-16s | %-4s | %-8s | %-14s |%n",
                "#", "Column Name", "SQL Type", "Size", "Nullable", "Auto Increment");
            System.out.println(border);

            for (int i = 1; i <= columnCount; i++) {
                String nullable = switch (meta.isNullable(i)) {
                    case ResultSetMetaData.columnNoNulls -> "NO";
                    case ResultSetMetaData.columnNullable -> "YES";
                    default -> "UNKNOWN";
                };
                String autoInc = meta.isAutoIncrement(i) ? "YES" : "NO";

                System.out.printf("| %-3d | %-16s | %-16s | %-4d | %-8s | %-14s |%n",
                    i,
                    meta.getColumnName(i),
                    meta.getColumnTypeName(i),
                    meta.getColumnDisplaySize(i),
                    nullable,
                    autoInc
                );
            }
            System.out.println(border);
        } catch (SQLException e) {
            handleSqlException("fetching table metadata", e);
        }
    }

    // -------------------------------------------------------------------------
    // Helper Methods: Tabular Formatting (Dynamic Columns via ResultSetMetaData)
    // -------------------------------------------------------------------------
    private static boolean displayStudentById(int id) {
        String sql = "SELECT id, name, email, age, course, marks FROM students WHERE id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return printResultSetTable(rs) > 0;
            }
        } catch (SQLException e) {
            handleSqlException("looking up student", e);
            return false;
        }
    }

    private static int printResultSetTable(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int columnCount = meta.getColumnCount();

        String[] headers = new String[columnCount];
        int[] widths = new int[columnCount];

        for (int i = 0; i < columnCount; i++) {
            headers[i] = meta.getColumnLabel(i + 1).toUpperCase();
            widths[i] = headers[i].length();
        }

        List<String[]> rows = new ArrayList<>();
        while (rs.next()) {
            String[] row = new String[columnCount];
            for (int i = 0; i < columnCount; i++) {
                Object value = rs.getObject(i + 1);
                String text;
                if (value == null) {
                    text = "NULL";
                } else if (value instanceof Double d) {
                    text = String.format("%.2f", d);
                } else {
                    text = value.toString();
                }
                row[i] = text;
                if (text.length() > widths[i]) {
                    widths[i] = text.length();
                }
            }
            rows.add(row);
        }

        if (rows.isEmpty()) {
            System.out.println("[INFO] No matching student records found.");
            return 0;
        }

        String border = buildBorder(widths);
        System.out.println(border);
        System.out.println(buildRow(headers, widths));
        System.out.println(border);
        for (String[] row : rows) {
            System.out.println(buildRow(row, widths));
        }
        System.out.println(border);
        System.out.println("Total record(s): " + rows.size());
        return rows.size();
    }

    private static String buildBorder(int[] widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : widths) {
            sb.append("-".repeat(w + 2)).append("+");
        }
        return sb.toString();
    }

    private static String buildRow(String[] values, int[] widths) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < values.length; i++) {
            sb.append(" ")
              .append(String.format("%-" + widths[i] + "s", values[i]))
              .append(" |");
        }
        return sb.toString();
    }

    // -------------------------------------------------------------------------
    // Helper Methods: Input Validation
    // -------------------------------------------------------------------------
    private static String readNonEmptyString(Scanner scanner, String prompt, int maxLength) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                System.out.println("[VALIDATION] Value cannot be empty. Please try again.");
            } else if (input.length() > maxLength) {
                System.out.println("[VALIDATION] Value exceeds maximum length of " + maxLength + " characters.");
            } else {
                return input;
            }
        }
    }

    private static String readValidEmail(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String email = scanner.nextLine().trim();
            if (email.length() <= 100 && EMAIL_PATTERN.matcher(email).matches()) {
                return email;
            }
            System.out.println("[VALIDATION] Invalid email format (example: student@example.com). Please try again.");
        }
    }

    private static int readValidAge(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = scanner.nextLine().trim();
            try {
                int age = Integer.parseInt(raw);
                if (age > 0 && age <= 120) {
                    return age;
                }
                System.out.println("[VALIDATION] Age must be greater than 0 and at most 120.");
            } catch (NumberFormatException e) {
                System.out.println("[VALIDATION] Please enter a valid whole number for age.");
            }
        }
    }

    private static double readValidMarks(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = scanner.nextLine().trim();
            try {
                double marks = Double.parseDouble(raw);
                if (marks >= 0.0 && marks <= 100.0) {
                    return marks;
                }
                System.out.println("[VALIDATION] Marks must be between 0 and 100.");
            } catch (NumberFormatException e) {
                System.out.println("[VALIDATION] Please enter a valid numeric value for marks.");
            }
        }
    }

    private static int readPositiveInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(raw);
                if (value > 0) {
                    return value;
                }
                System.out.println("[VALIDATION] Please enter a positive integer.");
            } catch (NumberFormatException e) {
                System.out.println("[VALIDATION] Invalid number. Please enter a valid integer.");
            }
        }
    }

    private static int readIntInRange(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String raw = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(raw);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("[VALIDATION] Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("[VALIDATION] Invalid input. Please enter a number.");
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helper Methods: SQL Exception Handling
    // -------------------------------------------------------------------------
    private static void handleSqlException(String action, SQLException e) {
        if (e instanceof SQLIntegrityConstraintViolationException || e.getErrorCode() == 1062) {
            System.out.println("[ERROR] Duplicate entry: a student with that email already exists.");
        } else if (e.getErrorCode() == 1054 || e.getErrorCode() == 1146) {
            System.out.println("[ERROR] Database table/column mismatch while " + action + ": " + e.getMessage());
            System.out.println("        Please make sure you have executed schema.sql in MySQL Workbench.");
        } else if ("08S01".equals(e.getSQLState()) || "28000".equals(e.getSQLState())) {
            System.out.println("[ERROR] Database connection/authentication failed: " + e.getMessage());
            System.out.println("        Check that MySQL is running and credentials in DBConnection.java are correct.");
        } else {
            System.out.println("[ERROR] Database error while " + action + ": " + e.getMessage()
                + " (SQLState: " + e.getSQLState() + ", ErrorCode: " + e.getErrorCode() + ")");
        }
    }
}
