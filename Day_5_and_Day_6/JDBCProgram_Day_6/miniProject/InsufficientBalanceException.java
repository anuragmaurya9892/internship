package Day_5_and_Day_6.JDBCProgram_Day_6.miniProject;

import java.math.BigDecimal;

/**
 * Custom business exception thrown when a withdrawal or fund transfer
 * exceeds the available account balance.
 */
public class InsufficientBalanceException extends Exception {

    private final int accountId;
    private final BigDecimal availableBalance;
    private final BigDecimal requestedAmount;

    public InsufficientBalanceException(int accountId, BigDecimal availableBalance, BigDecimal requestedAmount) {
        super(String.format(
            "Insufficient balance in Account #%d. Available: %s, Requested: %s",
            accountId, availableBalance.toPlainString(), requestedAmount.toPlainString()
        ));
        this.accountId = accountId;
        this.availableBalance = availableBalance;
        this.requestedAmount = requestedAmount;
    }

    public int getAccountId() {
        return accountId;
    }

    public BigDecimal getAvailableBalance() {
        return availableBalance;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }
}
