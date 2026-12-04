package Day_5_and_Day_6.JDBCPrograms;

import java.sql.*;

public class InsertStudent {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/studentdb";
        String user = "root";
        String password = "root";
        String sql = "INSERT INTO students VALUES(?,?,?,?)";

        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, 4);
            ps.setString(2, "Sneha");
            ps.setInt(3, 20);
            ps.setString(4, "sneha@gmail.com");

            ps.executeUpdate();
            System.out.println("Record Inserted Successfully!");
        } catch (SQLException e) {
            System.out.println(e);
        }
    }
}
