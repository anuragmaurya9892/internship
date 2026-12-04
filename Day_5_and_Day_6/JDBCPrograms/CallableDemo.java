package Day_5_and_Day_6.JDBCPrograms;

import java.sql.*;

public class CallableDemo {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/studentdb";
        String user = "root";
        String password = "root";

        try (Connection con = DriverManager.getConnection(url, user, password);
             CallableStatement cs = con.prepareCall("{CALL getStudent()}");
             ResultSet rs = cs.executeQuery()) {

            while (rs.next()) {
                System.out.println(rs.getInt(1) + " " + rs.getString(2));
            }
        } catch (SQLException e) {
            System.out.println(e);
        }
    }
}
