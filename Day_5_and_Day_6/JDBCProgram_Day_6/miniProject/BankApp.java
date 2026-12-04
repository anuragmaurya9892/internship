package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Pattern;

/**
 * Console-based Bank Account Management System using pure JDBC and the DAO Pattern.
 * All database operations are strictly delegated to AccountDAO and TransactionDAO.
 */
public class BankApp {

    private static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final int MINI_STATEMENT_LIMIT = 5;

    private final TransactionDAO transactionDAO;
    private final AccountDAO accountDAO;

    public BankApp() {
        this.transactionDAO = new TransactionDAO();
        this.accountDAO = new AccountDAO(this.transactionDAO);
    }

    public static void main(String[] args) {
        BankApp app = new BankApp();
        app.run();
    }

    public void run() {
        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMenu();
                int choice = readIntInRange(scanner, "Enter your choice (1-10): ", 1, 10);

                switch (choice) {
                    case 1 -> handleCreateAccount(scanner);
                    case 2 -> handleDeposit(scanner);
                    case 3 -> handleWithdraw(scanner);
                    case 4 -> handleFundTransfer(scanner);
                    case 5 -> handleViewAccountDetails(scanner);
                    case 6 -> handleViewAllAccounts();
                    case 7 -> handleMiniStatement(scanner);
                    case 8 -> handleBatchCreateAccounts(scanner);
                    case 9 -> handleUpdateBalanceViaResultSet(scanner);
                    case 10 -> {
                        System.out.println("\nThank you for using Bank Account Management System. Goodbye!");
                        running = false;
                    }
                    default -> System.out.println("[ERROR] Invalid menu option.");
                }
            }
        }
    }

    private void printMenu() {
        System.out.println("\n===== Bank Account Management System =====");
        System.out.println("1. Create New Account");
        System.out.println("2. Deposit Money");
        System.out.println("3. Withdraw Money");
        System.out.println("4. Fund Transfer");
        System.out.println("5. View Account Details");
        System.out.println("6. View All Accounts");
        System.out.println("7. Mini Statement");
        System.out.println("8. Batch Create Accounts");
        System.out.println("9. Update Balance via Updatable ResultSet (Bonus)");
        System.out.println("10. Exit");
        System.out.println("==========================================");
    }

    // -------------------------------------------------------------------------
    // 1. Create New Account
    // -------------------------------------------------------------------------
    private void handleCreateAccount(Scanner scanner) {
        System.out.println("\n--- Create New Account ---");
        String holder = readNonEmptyString(scanner, "Account Holder Name       : ", 100);
        String email = readValidEmail(scanner, "Email Address             : ");
        String accountType = readAccountType(scanner);
        BigDecimal initialBalance = readNonNegativeMoney(scanner, "Initial Deposit (>= 0.00) : ");

        Account account = new Account(holder, email, initialBalance, accountType, Date.valueOf(LocalDate.now()));
        try {
            int newId = accountDAO.createAccount(account);
            System.out.println("[SUCCESS] Account created successfully!");
            System.out.println("  Account ID   : " + newId);
            System.out.println("  Holder       : " + account.getAccountHolder());
            System.out.println("  Type         : " + account.getAccountType());
            System.out.println("  Balance      : " + account.getBalance());
            System.out.println("  Created Date : " + account.getCreatedDate());
        } catch (SQLException e) {
            handleSQLException("creating account", e);
        } catch (IllegalArgumentException e) {
            System.out.println("[VALIDATION ERROR] " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // 2. Deposit Money
    // -------------------------------------------------------------------------
    private void handleDeposit(Scanner scanner) {
        System.out.println("\n--- Deposit Money ---");
        int accountId = readPositiveInt(scanner, "Enter Account ID          : ");
        BigDecimal amount = readPositiveMoney(scanner, "Enter Deposit Amount      : ");
        String desc = readOptionalString(scanner, "Description (optional)    : ", 200);

        try {
            BigDecimal updatedBalance = accountDAO.deposit(accountId, amount, desc);
            System.out.printf("[SUCCESS] Deposited %s into Account #%d. New Balance: %s%n",
                amount.toPlainString(), accountId, updatedBalance.toPlainString());
        } catch (AccountNotFoundException e) {
            System.out.println("[ERROR] " + e.getMessage());
        } catch (SQLException e) {
            handleSQLException("depositing money", e);
        } catch (IllegalArgumentException e) {
            System.out.println("[VALIDATION ERROR] " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // 3. Withdraw Money
    // -------------------------------------------------------------------------
    private void handleWithdraw(Scanner scanner) {
        System.out.println("\n--- Withdraw Money ---");
        int accountId = readPositiveInt(scanner, "Enter Account ID          : ");
        BigDecimal amount = readPositiveMoney(scanner, "Enter Withdrawal Amount   : ");
        String desc = readOptionalString(scanner, "Description (optional)    : ", 200);

        try {
            BigDecimal updatedBalance = accountDAO.withdraw(accountId, amount, desc);
            System.out.printf("[SUCCESS] Withdrew %s from Account #%d. New Balance: %s%n",
                amount.toPlainString(), accountId, updatedBalance.toPlainString());
        } catch (InsufficientBalanceException | AccountNotFoundException e) {
            System.out.println("[BUSINESS ERROR] " + e.getMessage());
        } catch (SQLException e) {
            handleSQLException("withdrawing money", e);
        } catch (IllegalArgumentException e) {
            System.out.println("[VALIDATION ERROR] " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // 4. Fund Transfer (Atomic Transaction)
    // -------------------------------------------------------------------------
    private void handleFundTransfer(Scanner scanner) {
        System.out.println("\n--- Fund Transfer ---");
        int fromId = readPositiveInt(scanner, "From Account ID           : ");
        int toId = readPositiveInt(scanner, "To Account ID             : ");
        if (fromId == toId) {
            System.out.println("[VALIDATION ERROR] Source and destination accounts cannot be the same.");
            return;
        }
        BigDecimal amount = readPositiveMoney(scanner, "Transfer Amount           : ");
        String desc = readOptionalString(scanner, "Description (optional)    : ", 150);

        try {
            accountDAO.transferFunds(fromId, toId, amount, desc);
            System.out.printf("[SUCCESS] Transferred %s from Account #%d to Account #%d (Transaction Committed).%n",
                amount.toPlainString(), fromId, toId);
        } catch (InsufficientBalanceException | AccountNotFoundException e) {
            System.out.println("[TRANSACTION ROLLED BACK] " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[TRANSACTION ROLLED BACK] Database error occurred during transfer.");
            handleSQLException("transferring funds", e);
        } catch (IllegalArgumentException e) {
            System.out.println("[VALIDATION ERROR] " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // 5. View Account Details
    // -------------------------------------------------------------------------
    private void handleViewAccountDetails(Scanner scanner) {
        System.out.println("\n--- View Account Details ---");
        int accountId = readPositiveInt(scanner, "Enter Account ID          : ");

        try {
            Account account = accountDAO.getAccountById(accountId);
            System.out.println("+------------------+--------------------------------+");
            System.out.printf("| %-16s | %-30d |%n", "Account ID", account.getAccountId());
            System.out.printf("| %-16s | %-30s |%n", "Account Holder", account.getAccountHolder());
            System.out.printf("| %-16s | %-30s |%n", "Email", account.getEmail());
            System.out.printf("| %-16s | %-30s |%n", "Account Type", account.getAccountType());
            System.out.printf("| %-16s | %-30s |%n", "Balance", account.getBalance().toPlainString());
            System.out.printf("| %-16s | %-30s |%n", "Created Date", account.getCreatedDate());
            System.out.println("+------------------+--------------------------------+");
        } catch (AccountNotFoundException e) {
            System.out.println("[ERROR] " + e.getMessage());
        } catch (SQLException e) {
            handleSQLException("fetching account details", e);
        }
    }

    // -------------------------------------------------------------------------
    // 6. View All Accounts (ResultSet + ResultSetMetaData)
    // -------------------------------------------------------------------------
    private void handleViewAllAccounts() {
        System.out.println("\n--- All Accounts (via ResultSetMetaData) ---");
        try {
            AccountDAO.AccountTableData table = accountDAO.getAllAccountsWithMetadata();
            List<String> headers = table.columnLabels();
            List<String> types = table.columnTypes();
            List<List<String>> rows = table.rows();

            if (rows.isEmpty()) {
                System.out.println("No accounts found in the database.");
                return;
            }

            // Compute dynamic column widths using ResultSetMetaData headers and row data
            int colCount = headers.size();
            int[] widths = new int[colCount];
            for (int c = 0; c < colCount; c++) {
                widths[c] = headers.get(c).length();
            }
            for (List<String> row : rows) {
                for (int c = 0; c < colCount; c++) {
                    widths[c] = Math.max(widths[c], row.get(c).length());
                }
            }

            printDivider(widths);
            printRow(headers, widths);
            printDivider(widths);
            for (List<String> row : rows) {
                printRow(row, widths);
            }
            printDivider(widths);
            System.out.println("Total Accounts: " + rows.size());

            // Display brief ResultSetMetaData summary
            System.out.print("Metadata Columns: ");
            for (int c = 0; c < colCount; c++) {
                System.out.print(headers.get(c) + " (" + types.get(c) + ")");
                if (c < colCount - 1) {
                    System.out.print(", ");
                }
            }
            System.out.println();
        } catch (SQLException e) {
            handleSQLException("viewing all accounts", e);
        }
    }

    // -------------------------------------------------------------------------
    // 7. Mini Statement (Last 5 Transactions)
    // -------------------------------------------------------------------------
    private void handleMiniStatement(Scanner scanner) {
        System.out.println("\n--- Mini Statement (Last " + MINI_STATEMENT_LIMIT + " Transactions) ---");
        int accountId = readPositiveInt(scanner, "Enter Account ID          : ");

        try {
            Account account = accountDAO.getAccountById(accountId);
            List<Transaction> txns = transactionDAO.getMiniStatement(accountId, MINI_STATEMENT_LIMIT);

            System.out.printf("Account #%d | Holder: %s | Current Balance: %s%n",
                account.getAccountId(), account.getAccountHolder(), account.getBalance().toPlainString());

            if (txns.isEmpty()) {
                System.out.println("No transactions found for this account.");
                return;
            }

            System.out.println("+--------+--------+--------------+---------------------+----------------------------------------+");
            System.out.printf("| %-6s | %-6s | %12s | %-19s | %-38s |%n",
                "Txn ID", "Type", "Amount", "Timestamp", "Description");
            System.out.println("+--------+--------+--------------+---------------------+----------------------------------------+");
            for (Transaction txn : txns) {
                String ts = txn.getTxnDate() == null ? "" : txn.getTxnDate().toString();
                if (ts.length() > 19) {
                    ts = ts.substring(0, 19);
                }
                String desc = txn.getDescription() == null ? "" : txn.getDescription();
                if (desc.length() > 38) {
                    desc = desc.substring(0, 35) + "...";
                }
                System.out.printf("| %-6d | %-6s | %12s | %-19s | %-38s |%n",
                    txn.getTxnId(),
                    txn.getTxnType(),
                    txn.getAmount().toPlainString(),
                    ts,
                    desc);
            }
            System.out.println("+--------+--------+--------------+---------------------+----------------------------------------+");
        } catch (AccountNotFoundException e) {
            System.out.println("[ERROR] " + e.getMessage());
        } catch (SQLException e) {
            handleSQLException("fetching mini statement", e);
        }
    }

    // -------------------------------------------------------------------------
    // 8. Batch Create Accounts
    // -------------------------------------------------------------------------
    private void handleBatchCreateAccounts(Scanner scanner) {
        System.out.println("\n--- Batch Create Accounts ---");
        int count = readIntInRange(scanner, "How many accounts to create (1-20)? ", 1, 20);
        List<Account> batch = new ArrayList<>(count);

        for (int i = 1; i <= count; i++) {
            System.out.println("\nAccount #" + i + " of " + count + ":");
            String holder = readNonEmptyString(scanner, "  Account Holder Name       : ", 100);
            String email = readValidEmail(scanner, "  Email Address             : ");
            String accountType = readAccountType(scanner);
            BigDecimal initialBalance = readNonNegativeMoney(scanner, "  Initial Deposit (>= 0.00) : ");
            batch.add(new Account(holder, email, initialBalance, accountType, Date.valueOf(LocalDate.now())));
        }

        try {
            int[] results = accountDAO.batchCreateAccounts(batch);
            System.out.println("\n[SUCCESS] Batch executed! Created " + results.length + " account(s):");
            for (Account acc : batch) {
                System.out.printf("  ID=%d | Holder=%s | Email=%s | Type=%s | Balance=%s%n",
                    acc.getAccountId(), acc.getAccountHolder(), acc.getEmail(),
                    acc.getAccountType(), acc.getBalance().toPlainString());
            }
        } catch (SQLException e) {
            System.out.println("[BATCH ROLLED BACK] Failed to create batch accounts.");
            handleSQLException("batch creating accounts", e);
        } catch (IllegalArgumentException e) {
            System.out.println("[VALIDATION ERROR] " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // 9. Bonus: Update Balance via Updatable ResultSet
    // -------------------------------------------------------------------------
    private void handleUpdateBalanceViaResultSet(Scanner scanner) {
        System.out.println("\n--- Update Balance via Updatable ResultSet (Bonus) ---");
        int accountId = readPositiveInt(scanner, "Enter Account ID          : ");
        BigDecimal newBalance = readNonNegativeMoney(scanner, "Enter New Balance (>= 0)  : ");

        try {
            BigDecimal oldBalance = accountDAO.updateBalanceViaResultSet(accountId, newBalance);
            System.out.printf("[SUCCESS] Account #%d balance updated via Updatable ResultSet: %s -> %s%n",
                accountId, oldBalance.toPlainString(), newBalance.toPlainString());
        } catch (AccountNotFoundException e) {
            System.out.println("[ERROR] " + e.getMessage());
        } catch (SQLException e) {
            handleSQLException("updating balance via ResultSet", e);
        } catch (IllegalArgumentException e) {
            System.out.println("[VALIDATION ERROR] " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // SQLException Reporting Helper (Error Code, SQL State, Message, Chained)
    // -------------------------------------------------------------------------
    private void handleSQLException(String action, SQLException ex) {
        System.out.println("[SQL ERROR] Error while " + action + ":");
        SQLException current = ex;
        int depth = 0;
        while (current != null) {
            if (depth > 0) {
                System.out.println("  --- Chained SQLException #" + depth + " ---");
            }
            System.out.println("  Error Code : " + current.getErrorCode());
            System.out.println("  SQL State  : " + current.getSQLState());
            System.out.println("  Message    : " + current.getMessage());
            current = current.getNextException();
            depth++;
        }
    }

    // -------------------------------------------------------------------------
    // Table Formatting & Input Validation Helpers
    // -------------------------------------------------------------------------
    private void printDivider(int[] widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : widths) {
            sb.append("-".repeat(w + 2)).append("+");
        }
        System.out.println(sb);
    }

    private void printRow(List<String> cells, int[] widths) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < cells.size(); i++) {
            sb.append(" ").append(String.format("%-" + widths[i] + "s", cells.get(i))).append(" |");
        }
        System.out.println(sb);
    }

    private int readIntInRange(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("[INVALID] Please enter a number between %d and %d.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("[INVALID] Please enter a valid integer.");
            }
        }
    }

    private int readPositiveInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(line);
                if (val > 0) {
                    return val;
                }
                System.out.println("[INVALID] Value must be a positive integer.");
            } catch (NumberFormatException e) {
                System.out.println("[INVALID] Please enter a valid integer.");
            }
        }
    }

    private BigDecimal readPositiveMoney(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                BigDecimal val = new BigDecimal(line).setScale(2, RoundingMode.HALF_UP);
                if (val.compareTo(BigDecimal.ZERO) > 0) {
                    return val;
                }
                System.out.println("[INVALID] Amount must be greater than 0.00.");
            } catch (NumberFormatException e) {
                System.out.println("[INVALID] Please enter a valid numeric amount (e.g., 1500.50).");
            }
        }
    }

    private BigDecimal readNonNegativeMoney(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                BigDecimal val = new BigDecimal(line).setScale(2, RoundingMode.HALF_UP);
                if (val.compareTo(BigDecimal.ZERO) >= 0) {
                    return val;
                }
                System.out.println("[INVALID] Amount cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("[INVALID] Please enter a valid numeric amount (e.g., 5000.00).");
            }
        }
    }

    private String readNonEmptyString(Scanner scanner, String prompt, int maxLen) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            if (!line.isEmpty() && line.length() <= maxLen) {
                return line;
            }
            System.out.println("[INVALID] Input must be 1 to " + maxLen + " characters long.");
        }
    }

    private String readOptionalString(Scanner scanner, String prompt, int maxLen) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            if (line.length() <= maxLen) {
                return line;
            }
            System.out.println("[INVALID] Input cannot exceed " + maxLen + " characters.");
        }
    }

    private String readValidEmail(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String email = scanner.nextLine().trim();
            if (email.length() <= 100 && EMAIL_PATTERN.matcher(email).matches()) {
                return email;
            }
            System.out.println("[INVALID] Please enter a valid email address (e.g., user@example.com).");
        }
    }

    private String readAccountType(Scanner scanner) {
        while (true) {
            System.out.print("Account Type (Savings/Current): ");
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("Savings")) {
                return "Savings";
            }
            if (input.equalsIgnoreCase("Current")) {
                return "Current";
            }
            System.out.println("[INVALID] Please enter either 'Savings' or 'Current'.");
        }
    }
}
