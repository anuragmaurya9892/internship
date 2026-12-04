package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO class encapsulating all database operations for the 'accounts' table.
 * Demonstrates PreparedStatement, BigDecimal/Date data types, ResultSetMetaData,
 * Transaction Management (commit/rollback/savepoint), Batch Processing, and Updatable ResultSet.
 */
public class AccountDAO {

    private final TransactionDAO transactionDAO;

    public AccountDAO(TransactionDAO transactionDAO) {
        this.transactionDAO = transactionDAO;
    }

    /**
     * Immutable container holding ResultSetMetaData column details and formatted rows
     * returned by getAllAccountsWithMetadata().
     */
    public record AccountTableData(
        List<String> columnLabels,
        List<String> columnTypes,
        List<List<String>> rows
    ) {}

    /**
     * 1. Create a new bank account using PreparedStatement + DECIMAL/DATE data types.
     * Logs an opening CREDIT transaction if the initial balance is greater than 0.
     */
    public int createAccount(Account account) throws SQLException {
        BigDecimal initialBalance = normalizeMoney(account.getBalance());
        if (initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Initial balance cannot be negative.");
        }
        Date createdDate = account.getCreatedDate() != null
            ? account.getCreatedDate()
            : Date.valueOf(LocalDate.now());

        String sql =
            "INSERT INTO accounts (account_holder, email, balance, account_type, created_date) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, account.getAccountHolder());
                pstmt.setString(2, account.getEmail());
                pstmt.setBigDecimal(3, initialBalance);
                pstmt.setString(4, account.getAccountType());
                pstmt.setDate(5, createdDate);
                pstmt.executeUpdate();

                int generatedId = -1;
                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedId = keys.getInt(1);
                        account.setAccountId(generatedId);
                        account.setBalance(initialBalance);
                        account.setCreatedDate(createdDate);
                    }
                }

                if (generatedId != -1 && initialBalance.compareTo(BigDecimal.ZERO) > 0) {
                    transactionDAO.logTransaction(
                        conn, generatedId, "CREDIT", initialBalance, "Initial opening deposit");
                }

                conn.commit();
                return generatedId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * 2. Deposit money into an account atomically (update balance + log CREDIT transaction).
     */
    public BigDecimal deposit(int accountId, BigDecimal amount, String description)
            throws SQLException, AccountNotFoundException {
        BigDecimal creditAmount = validatePositiveAmount(amount);
        String note = (description == null || description.isBlank()) ? "Cash Deposit" : description.trim();

        String lockSql = "SELECT balance FROM accounts WHERE account_id = ? FOR UPDATE";
        String updateSql = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal currentBalance = fetchLockedBalance(conn, lockSql, accountId);
                BigDecimal newBalance = currentBalance.add(creditAmount);

                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setBigDecimal(1, creditAmount);
                    updateStmt.setInt(2, accountId);
                    updateStmt.executeUpdate();
                }

                transactionDAO.logTransaction(conn, accountId, "CREDIT", creditAmount, note);
                conn.commit();
                return newBalance;
            } catch (SQLException | AccountNotFoundException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * 3. Withdraw money from an account with balance verification and business exception handling.
     */
    public BigDecimal withdraw(int accountId, BigDecimal amount, String description)
            throws SQLException, AccountNotFoundException, InsufficientBalanceException {
        BigDecimal debitAmount = validatePositiveAmount(amount);
        String note = (description == null || description.isBlank()) ? "Cash Withdrawal" : description.trim();

        String lockSql = "SELECT balance FROM accounts WHERE account_id = ? FOR UPDATE";
        String updateSql = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal currentBalance = fetchLockedBalance(conn, lockSql, accountId);
                if (currentBalance.compareTo(debitAmount) < 0) {
                    throw new InsufficientBalanceException(accountId, currentBalance, debitAmount);
                }

                BigDecimal newBalance = currentBalance.subtract(debitAmount);

                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setBigDecimal(1, debitAmount);
                    updateStmt.setInt(2, accountId);
                    updateStmt.executeUpdate();
                }

                transactionDAO.logTransaction(conn, accountId, "DEBIT", debitAmount, note);
                conn.commit();
                return newBalance;
            } catch (SQLException | AccountNotFoundException | InsufficientBalanceException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * 4. Atomic Fund Transfer between two accounts using setAutoCommit(false),
     * Savepoint, commit(), and rollback(). Both debit and credit succeed or both fail.
     */
    public void transferFunds(int fromAccountId, int toAccountId, BigDecimal amount, String description)
            throws SQLException, AccountNotFoundException, InsufficientBalanceException {
        if (fromAccountId == toAccountId) {
            throw new IllegalArgumentException("Source and destination accounts must be different.");
        }
        BigDecimal transferAmount = validatePositiveAmount(amount);
        String note = (description == null || description.isBlank()) ? "Fund Transfer" : description.trim();

        String lockSql = "SELECT balance FROM accounts WHERE account_id = ? FOR UPDATE";
        String debitSql = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
        String creditSql = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            Savepoint afterDebit = null;

            try {
                // Lock accounts in deterministic ascending ID order to avoid deadlocks
                int firstLockId = Math.min(fromAccountId, toAccountId);
                int secondLockId = Math.max(fromAccountId, toAccountId);
                BigDecimal firstBalance = fetchLockedBalance(conn, lockSql, firstLockId);
                BigDecimal secondBalance = fetchLockedBalance(conn, lockSql, secondLockId);

                BigDecimal sourceBalance = (fromAccountId == firstLockId) ? firstBalance : secondBalance;
                if (sourceBalance.compareTo(transferAmount) < 0) {
                    throw new InsufficientBalanceException(fromAccountId, sourceBalance, transferAmount);
                }

                // Step 1: Debit source account
                try (PreparedStatement debitStmt = conn.prepareStatement(debitSql)) {
                    debitStmt.setBigDecimal(1, transferAmount);
                    debitStmt.setInt(2, fromAccountId);
                    debitStmt.executeUpdate();
                }

                // Mark savepoint after debit step
                afterDebit = conn.setSavepoint("AfterDebit");

                // Step 2: Credit destination account
                try (PreparedStatement creditStmt = conn.prepareStatement(creditSql)) {
                    creditStmt.setBigDecimal(1, transferAmount);
                    creditStmt.setInt(2, toAccountId);
                    int creditedRows = creditStmt.executeUpdate();
                    if (creditedRows == 0) {
                        throw new AccountNotFoundException(toAccountId);
                    }
                }

                // Step 3: Log DEBIT and CREDIT records via TransactionDAO
                transactionDAO.logTransaction(
                    conn, fromAccountId, "DEBIT", transferAmount,
                    "Transfer to Account #" + toAccountId + " - " + note);
                transactionDAO.logTransaction(
                    conn, toAccountId, "CREDIT", transferAmount,
                    "Transfer from Account #" + fromAccountId + " - " + note);

                conn.commit();
            } catch (SQLException | AccountNotFoundException | InsufficientBalanceException e) {
                if (afterDebit != null) {
                    // Roll back post-debit work to savepoint first, then roll back entire transfer for atomicity
                    try {
                        conn.rollback(afterDebit);
                    } catch (SQLException ignored) {
                        // Fall through to full rollback
                    }
                }
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * 5. Fetch a single account by ID using PreparedStatement + ResultSet.
     */
    public Account getAccountById(int accountId) throws SQLException, AccountNotFoundException {
        String sql =
            "SELECT account_id, account_holder, email, balance, account_type, created_date "
                + "FROM accounts WHERE account_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, accountId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Account(
                        rs.getInt("account_id"),
                        rs.getString("account_holder"),
                        rs.getString("email"),
                        rs.getBigDecimal("balance"),
                        rs.getString("account_type"),
                        rs.getDate("created_date")
                    );
                }
            }
        }
        throw new AccountNotFoundException(accountId);
    }

    /**
     * 6. Fetch all accounts along with column metadata using ResultSet + ResultSetMetaData.
     */
    public AccountTableData getAllAccountsWithMetadata() throws SQLException {
        String sql =
            "SELECT account_id, account_holder, email, balance, account_type, created_date "
                + "FROM accounts ORDER BY account_id";

        List<String> labels = new ArrayList<>();
        List<String> types = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            for (int i = 1; i <= columnCount; i++) {
                labels.add(metaData.getColumnLabel(i));
                types.add(metaData.getColumnTypeName(i));
            }

            while (rs.next()) {
                List<String> row = new ArrayList<>(columnCount);
                for (int i = 1; i <= columnCount; i++) {
                    Object value = rs.getObject(i);
                    row.add(value == null ? "NULL" : value.toString());
                }
                rows.add(row);
            }
        }
        return new AccountTableData(labels, types, rows);
    }

    /**
     * 7. Insert multiple accounts at once using Batch Processing (addBatch + executeBatch).
     */
    public int[] batchCreateAccounts(List<Account> accounts) throws SQLException {
        if (accounts == null || accounts.isEmpty()) {
            return new int[0];
        }

        String sql =
            "INSERT INTO accounts (account_holder, email, balance, account_type, created_date) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                for (Account acc : accounts) {
                    BigDecimal bal = normalizeMoney(acc.getBalance());
                    if (bal.compareTo(BigDecimal.ZERO) < 0) {
                        throw new IllegalArgumentException(
                            "Negative balance not allowed for account holder: " + acc.getAccountHolder());
                    }
                    Date createdDate = acc.getCreatedDate() != null
                        ? acc.getCreatedDate()
                        : Date.valueOf(LocalDate.now());
                    acc.setBalance(bal);
                    acc.setCreatedDate(createdDate);

                    pstmt.setString(1, acc.getAccountHolder());
                    pstmt.setString(2, acc.getEmail());
                    pstmt.setBigDecimal(3, bal);
                    pstmt.setString(4, acc.getAccountType());
                    pstmt.setDate(5, createdDate);
                    pstmt.addBatch();
                }

                int[] updateCounts = pstmt.executeBatch();

                try (ResultSet keys = pstmt.getGeneratedKeys()) {
                    int idx = 0;
                    while (keys.next() && idx < accounts.size()) {
                        int generatedId = keys.getInt(1);
                        Account acc = accounts.get(idx);
                        acc.setAccountId(generatedId);
                        if (acc.getBalance().compareTo(BigDecimal.ZERO) > 0) {
                            transactionDAO.logTransaction(
                                conn, generatedId, "CREDIT", acc.getBalance(),
                                "Initial opening deposit (Batch)");
                        }
                        idx++;
                    }
                }

                conn.commit();
                return updateCounts;
            } catch (SQLException | IllegalArgumentException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * 8. Bonus Requirement: Update an account balance using an Updatable ResultSet
     * (TYPE_SCROLL_INSENSITIVE, CONCUR_UPDATABLE).
     * Returns the previous balance before the update.
     */
    public BigDecimal updateBalanceViaResultSet(int accountId, BigDecimal newBalance)
            throws SQLException, AccountNotFoundException {
        BigDecimal normalizedNew = normalizeMoney(newBalance);
        if (normalizedNew.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("New balance cannot be negative.");
        }

        // Primary key (account_id) is included so MySQL allows CONCUR_UPDATABLE ResultSet
        String sql = "SELECT account_id, account_holder, balance FROM accounts WHERE account_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(
                     sql,
                     ResultSet.TYPE_SCROLL_INSENSITIVE,
                     ResultSet.CONCUR_UPDATABLE)) {

                pstmt.setInt(1, accountId);

                try (ResultSet rs = pstmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new AccountNotFoundException(accountId);
                    }

                    BigDecimal oldBalance = normalizeMoney(rs.getBigDecimal("balance"));
                    rs.updateBigDecimal("balance", normalizedNew);
                    rs.updateRow(); // Commit change through the updatable ResultSet

                    BigDecimal delta = normalizedNew.subtract(oldBalance);
                    if (delta.compareTo(BigDecimal.ZERO) != 0) {
                        String txnType = delta.compareTo(BigDecimal.ZERO) > 0 ? "CREDIT" : "DEBIT";
                        transactionDAO.logTransaction(
                            conn, accountId, txnType, delta.abs(),
                            "Balance adjusted via Updatable ResultSet");
                    }

                    conn.commit();
                    return oldBalance;
                }
            } catch (SQLException | AccountNotFoundException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private BigDecimal fetchLockedBalance(Connection conn, String lockSql, int accountId)
            throws SQLException, AccountNotFoundException {
        try (PreparedStatement lockStmt = conn.prepareStatement(lockSql)) {
            lockStmt.setInt(1, accountId);
            try (ResultSet rs = lockStmt.executeQuery()) {
                if (!rs.next()) {
                    throw new AccountNotFoundException(accountId);
                }
                return normalizeMoney(rs.getBigDecimal("balance"));
            }
        }
    }

    private BigDecimal validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        return normalizeMoney(amount);
    }

    private BigDecimal normalizeMoney(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
