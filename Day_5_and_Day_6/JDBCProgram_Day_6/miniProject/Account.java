package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

import java.math.BigDecimal;
import java.sql.Date;

/**
 * Model class (POJO) representing a row in the 'accounts' table.
 * Uses BigDecimal for precise currency storage and java.sql.Date for dates.
 */
public class Account {

    private int accountId;
    private String accountHolder;
    private String email;
    private BigDecimal balance;
    private String accountType; // Savings / Current
    private Date createdDate;

    public Account() {
    }

    public Account(String accountHolder, String email, BigDecimal balance,
                   String accountType, Date createdDate) {
        this.accountHolder = accountHolder;
        this.email = email;
        this.balance = balance;
        this.accountType = accountType;
        this.createdDate = createdDate;
    }

    public Account(int accountId, String accountHolder, String email,
                   BigDecimal balance, String accountType, Date createdDate) {
        this.accountId = accountId;
        this.accountHolder = accountHolder;
        this.email = email;
        this.balance = balance;
        this.accountType = accountType;
        this.createdDate = createdDate;
    }

    public int getAccountId() {
        return accountId;
    }

    public void setAccountId(int accountId) {
        this.accountId = accountId;
    }

    public String getAccountHolder() {
        return accountHolder;
    }

    public void setAccountHolder(String accountHolder) {
        this.accountHolder = accountHolder;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public Date getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Date createdDate) {
        this.createdDate = createdDate;
    }

    @Override
    public String toString() {
        return String.format(
            "Account{id=%d, holder='%s', email='%s', balance=%s, type='%s', createdDate=%s}",
            accountId, accountHolder, email, balance, accountType, createdDate
        );
    }
}
