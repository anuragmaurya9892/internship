package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * Model class (POJO) representing a row in the 'transactions' table.
 */
public class Transaction {

    private int txnId;
    private int accountId;
    private String txnType; // DEBIT / CREDIT
    private BigDecimal amount;
    private Timestamp txnDate;
    private String description;

    public Transaction() {
    }

    public Transaction(int accountId, String txnType, BigDecimal amount, String description) {
        this.accountId = accountId;
        this.txnType = txnType;
        this.amount = amount;
        this.description = description;
    }

    public Transaction(int txnId, int accountId, String txnType,
                       BigDecimal amount, Timestamp txnDate, String description) {
        this.txnId = txnId;
        this.accountId = accountId;
        this.txnType = txnType;
        this.amount = amount;
        this.txnDate = txnDate;
        this.description = description;
    }

    public int getTxnId() {
        return txnId;
    }

    public void setTxnId(int txnId) {
        this.txnId = txnId;
    }

    public int getAccountId() {
        return accountId;
    }

    public void setAccountId(int accountId) {
        this.accountId = accountId;
    }

    public String getTxnType() {
        return txnType;
    }

    public void setTxnType(String txnType) {
        this.txnType = txnType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Timestamp getTxnDate() {
        return txnDate;
    }

    public void setTxnDate(Timestamp txnDate) {
        this.txnDate = txnDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
