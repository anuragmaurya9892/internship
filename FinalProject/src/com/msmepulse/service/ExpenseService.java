package com.msmepulse.service;

import com.msmepulse.dao.ExpenseDAO;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.CategoryTotal;
import com.msmepulse.model.Expense;
import com.msmepulse.util.ValidationUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExpenseService {
    public static final List<String> STANDARD_CATEGORIES = List.of(
            "Rent", "Utilities", "Transport & Logistics", "Staff Wages",
            "Packaging", "Maintenance", "Marketing", "Office Supplies", "Miscellaneous"
    );

    private final ExpenseDAO expenseDAO = new ExpenseDAO();

    public long createExpense(long businessId, long userId, Expense expense) {
        validateExpense(expense);
        expense.setBusinessId(businessId);
        expense.setCreatedBy(userId);
        return expenseDAO.create(expense);
    }

    public void updateExpense(long businessId, Expense expense) {
        Expense existing = expenseDAO.findById(expense.getId(), businessId);
        if (existing == null) {
            throw new ResourceNotFoundException("Expense record not found.");
        }
        validateExpense(expense);
        if (!expenseDAO.update(expense, businessId)) {
            throw new ResourceNotFoundException("Expense record not found.");
        }
    }

    public Expense getExpense(long businessId, long expenseId) {
        Expense e = expenseDAO.findById(expenseId, businessId);
        if (e == null) {
            throw new ResourceNotFoundException("Expense record not found.");
        }
        return e;
    }

    public List<Expense> listExpenses(long businessId, LocalDate from, LocalDate to, String category, String search) {
        return expenseDAO.list(businessId, from, to, category, search);
    }

    public List<CategoryTotal> totalsByCategory(long businessId, LocalDate from, LocalDate to) {
        List<CategoryTotal> totals = expenseDAO.totalsByCategory(businessId, from, to);
        BigDecimal max = totals.stream()
                .map(CategoryTotal::getTotal)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        if (max.compareTo(BigDecimal.ZERO) > 0) {
            totals.forEach(ct -> ct.setBarPercent(
                    ct.getTotal().multiply(BigDecimal.valueOf(100))
                            .divide(max, 0, RoundingMode.HALF_UP)
                            .intValue()
            ));
        }
        return totals;
    }

    public BigDecimal totalExpenses(long businessId, LocalDate from, LocalDate to) {
        return expenseDAO.sumByDateRange(businessId, from, to);
    }

    private void validateExpense(Expense expense) {
        Map<String, String> errors = new LinkedHashMap<>();
        expense.setCategory(ValidationUtil.trimToNull(expense.getCategory()));
        expense.setDescription(ValidationUtil.requireLength(ValidationUtil.trimToNull(expense.getDescription()), 500));

        if (expense.getCategory() == null || expense.getCategory().length() > 60) {
            errors.put("category", "Please select or enter an expense category (up to 60 characters).");
        }
        if (!ValidationUtil.isPositive(expense.getAmount())) {
            errors.put("amount", "Expense amount must be greater than zero.");
        }
        if (expense.getExpenseDate() == null) {
            errors.put("expenseDate", "Please select a valid expense date.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted expense fields.", errors);
        }
    }
}
