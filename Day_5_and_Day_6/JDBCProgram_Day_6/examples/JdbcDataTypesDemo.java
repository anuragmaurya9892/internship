package Day_5_and_Day_6.JDBCProgram_Day_6.examples;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;

public class JdbcDataTypesDemo {

    public static void main(String[] args) {
        System.out.println("===== Topic 1: JDBC Data Types Demo =====");

        String insertSql =
            "INSERT INTO products (name, price, created_date, updated_at, in_stock, rating, thumbnail) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String selectSql =
            "SELECT product_id, name, price, created_date, updated_at, in_stock, rating, thumbnail "
                + "FROM products WHERE product_id = ?";

        try (Connection conn = ExampleDBConnection.getConnection()) {
            int insertedId = -1;

            try (PreparedStatement pstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, "Laptop");
                pstmt.setBigDecimal(2, new BigDecimal("45999.50"));
                pstmt.setDate(3, Date.valueOf("2026-11-25"));
                pstmt.setTimestamp(4, Timestamp.from(Instant.now()));
                pstmt.setBoolean(5, true);
                pstmt.setDouble(6, 4.75);
                pstmt.setBytes(7, "SAMPLE_IMAGE_BYTES".getBytes(StandardCharsets.UTF_8));

                int rows = pstmt.executeUpdate();
                System.out.println("Inserted " + rows + " product row.");

                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        insertedId = keys.getInt(1);
                    }
                }
            }

            if (insertedId != -1) {
                try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                    selectStmt.setInt(1, insertedId);
                    try (ResultSet rs = selectStmt.executeQuery()) {
                        if (rs.next()) {
                            int id = rs.getInt("product_id");
                            String name = rs.getString("name");
                            BigDecimal price = rs.getBigDecimal("price");
                            Date createdDate = rs.getDate("created_date");
                            Timestamp updatedAt = rs.getTimestamp("updated_at");
                            boolean inStock = rs.getBoolean("in_stock");
                            double rating = rs.getDouble("rating");
                            byte[] thumbnail = rs.getBytes("thumbnail");

                            System.out.println("\nRetrieved Product Record:");
                            System.out.println("  ID (int)             : " + id);
                            System.out.println("  Name (String)        : " + name);
                            System.out.println("  Price (BigDecimal)   : " + price);
                            System.out.println("  Created (sql.Date)   : " + createdDate);
                            System.out.println("  Updated (Timestamp)  : " + updatedAt);
                            System.out.println("  In Stock (boolean)   : " + inStock);
                            System.out.println("  Rating (double)      : " + rating);
                            System.out.println("  Thumbnail (BLOB)     : "
                                + new String(thumbnail, StandardCharsets.UTF_8)
                                + " (" + thumbnail.length + " bytes)");
                        }
                    }
                }
            }
        } catch (SQLException e) {
            ExampleDBConnection.printSQLException(e);
        }
    }
}
