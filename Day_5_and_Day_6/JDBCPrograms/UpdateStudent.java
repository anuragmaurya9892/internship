package Day_5_and_Day_6.JDBCPrograms;

import java.sql.*;

public class UpdateStudent {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/studentdb";
        String user = "root";
        String password = "root";
        String sql = "UPDATE students SET age=? WHERE id=?";

        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, 23);
            ps.setInt(2, 1);

            ps.executeUpdate();
            System.out.println("Record Updated Successfully!");
        } catch (SQLException e) {
            System.out.println(e);
        }
    }
}
