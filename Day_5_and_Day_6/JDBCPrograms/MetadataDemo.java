package Day_5_and_Day_6.JDBCPrograms;

import java.sql.*;

public class MetadataDemo {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3306/studentdb";
        String user = "root";
        String password = "root";
        String sql = "SELECT * FROM students";

        try (Connection con = DriverManager.getConnection(url, user, password);
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            ResultSetMetaData md = rs.getMetaData();
            int n = md.getColumnCount();

            for (int i = 1; i <= n; i++) {
                System.out.println(md.getColumnName(i) + " - " + md.getColumnTypeName(i));
            }
        } catch (SQLException e) {
            System.out.println(e);
        }
    }
}
