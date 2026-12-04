package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

/**
 * Custom business exception thrown when an operation targets an account ID
 * that does not exist in the database.
 */
public class AccountNotFoundException extends Exception {

    private final int accountId;

    public AccountNotFoundException(int accountId) {
        super("Account not found with ID: " + accountId);
        this.accountId = accountId;
    }

    public int getAccountId() {
        return accountId;
    }
}
