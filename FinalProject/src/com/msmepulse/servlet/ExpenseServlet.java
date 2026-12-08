package com.msmepulse.servlet;

import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Expense;
import com.msmepulse.service.ExpenseService;
import com.msmepulse.util.DateUtil;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ExpenseServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient ExpenseService expenseService = new ExpenseService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        LocalDate[] range = DateUtil.resolveDateRange(req.getParameter("from"), req.getParameter("to"), 30);
        String category = ValidationUtil.trimToEmpty(req.getParameter("category"));
        if (category.isEmpty()) category = "ALL";
        String search = ValidationUtil.trimToEmpty(req.getParameter("search"));

        Long editId = ValidationUtil.parseLong(req.getParameter("editId"));
        if (editId != null) {
            try {
                req.setAttribute("editExpense", expenseService.getExpense(businessId, editId));
            } catch (ResourceNotFoundException e) {
                setFlashError(req, "Expense record not found.");
            }
        }

        List<Expense> expenses = expenseService.listExpenses(businessId, range[0], range[1], category, search);
        BigDecimal filteredTotal = expenses.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        req.setAttribute("activeNav", "expenses");
        req.setAttribute("expenses", expenses);
        req.setAttribute("filteredTotal", filteredTotal);
        req.setAttribute("categoryTotals", expenseService.totalsByCategory(businessId, range[0], range[1]));
        req.setAttribute("standardCategories", ExpenseService.STANDARD_CATEGORIES);
        req.setAttribute("fromDate", range[0].toString());
        req.setAttribute("toDate", range[1].toString());
        req.setAttribute("todayDate", DateUtil.today().toString());
        req.setAttribute("category", category);
        req.setAttribute("search", search);
        forward(req, resp, "expenses/list.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        long userId = getUserId(req);
        String pathInfo = req.getPathInfo();

        if ("/create".equals(pathInfo)) {
            Expense e = bindExpense(req);
            try {
                expenseService.createExpense(businessId, userId, e);
                setFlashSuccess(req, "Expense of \u20B9" + e.getAmount() + " recorded under " + e.getCategory() + ".");
            } catch (ValidationException ex) {
                setFlashError(req, ex.getMessage());
            }
            redirect(req, resp, "/expenses");
        } else if ("/update".equals(pathInfo)) {
            Long id = ValidationUtil.parseLong(req.getParameter("id"));
            if (id == null) {
                setFlashError(req, "Invalid expense ID.");
                redirect(req, resp, "/expenses");
                return;
            }
            Expense e = bindExpense(req);
            e.setId(id);
            try {
                expenseService.updateExpense(businessId, e);
                setFlashSuccess(req, "Expense updated successfully.");
            } catch (ValidationException | ResourceNotFoundException ex) {
                setFlashError(req, ex.getMessage());
            }
            redirect(req, resp, "/expenses");
        } else {
            sendNotFound(req, resp, "Invalid expense action.");
        }
    }

    private Expense bindExpense(HttpServletRequest req) {
        Expense e = new Expense();
        e.setCategory(req.getParameter("category"));
        e.setAmount(ValidationUtil.parseMoney(req.getParameter("amount")));
        e.setExpenseDate(ValidationUtil.parseDate(req.getParameter("expenseDate")));
        e.setDescription(req.getParameter("description"));
        return e;
    }
}
