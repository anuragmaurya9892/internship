package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class responsible for all database operations on the 'transactions' table.
 */
public class TransactionDAO {

    private static final String INSERT_TXN_SQL =
        "INSERT INTO transactions (account_id, txn_type, amount, description) VALUES (?, ?, ?, ?)";

    private static final String MINI_STATEMENT_SQL =
        "SELECT txn_id, account_id, txn_type, amount, txn_date, description "
            + "FROM transactions "
            + "WHERE account_id = ? "
            + "ORDER BY txn_date DESC, txn_id DESC "
            + "LIMIT ?";

    /**
     * Logs a transaction using an existing JDBC Connection so it participates
     * atomically in the caller's database transaction.
     */
    public int logTransaction(Connection conn, Transaction txn) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(INSERT_TXN_SQL, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, txn.getAccountId());
            pstmt.setString(2, txn.getTxnType());
            pstmt.setBigDecimal(3, txn.getAmount());
            pstmt.setString(4, txn.getDescription());
            pstmt.executeUpdate();

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    txn.setTxnId(generatedId);
                    return generatedId;
                }
            }
        }
        return -1;
    }

    /**
     * Convenience helper that creates a Transaction object and logs it using an existing Connection.
     */
    public int logTransaction(Connection conn, int accountId, String txnType,
                              BigDecimal amount, String description) throws SQLException {
        return logTransaction(conn, new Transaction(accountId, txnType, amount, description));
    }

    /**
     * Standalone transaction logging method opening its own connection.
     */
    public int logTransaction(Transaction txn) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return logTransaction(conn, txn);
        }
    }

    /**
     * Retrieves the most recent transactions (e.g., last 5) for an account.
     */
    public List<Transaction> getMiniStatement(int accountId, int limit) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(MINI_STATEMENT_SQL)) {

            pstmt.setInt(1, accountId);
            pstmt.setInt(2, limit);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Transaction txn = new Transaction(
                        rs.getInt("txn_id"),
                        rs.getInt("account_id"),
                        rs.getString("txn_type"),
                        rs.getBigDecimal("amount"),
                        rs.getTimestamp("txn_date"),
                        rs.getString("description")
                    );
                    transactions.add(txn);
                }
            }
        }
        return transactions;
    }
}
