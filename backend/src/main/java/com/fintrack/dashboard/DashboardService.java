package com.fintrack.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.category.TransactionType;
import com.fintrack.dashboard.DashboardDtos.BalanceSummary;
import com.fintrack.dashboard.DashboardDtos.DashboardResponse;
import com.fintrack.transaction.CategoryTotal;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;
import com.fintrack.transaction.TransactionRepository;

/**
 * Financial figures of one user. The dashboard and the AI assistant both use it,
 * so they always show the same numbers.
 */
@Service
public class DashboardService {

    private final TransactionRepository transactions;

    public DashboardService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    @Transactional(readOnly = true)
    public DashboardResponse summary(Long userId) {
        BalanceSummary balance = balance(userId, null, null);
        List<TransactionResponse> recent = transactions.findTop5ByUserIdOrderByTransactionDateDescIdDesc(userId)
            .stream().map(TransactionResponse::from).toList();
        return new DashboardResponse(balance.totalIncome(), balance.totalExpense(), balance.balance(), recent,
            expensesByCategory(userId, null, null));
    }

    @Transactional(readOnly = true)
    public BalanceSummary balance(Long userId, LocalDate from, LocalDate to) {
        BigDecimal income = orZero(transactions.sumAmount(userId, TransactionType.INCOME, from, to));
        BigDecimal expense = orZero(transactions.sumAmount(userId, TransactionType.EXPENSE, from, to));
        return new BalanceSummary(income, expense, income.subtract(expense), from, to);
    }

    @Transactional(readOnly = true)
    public List<CategoryTotal> expensesByCategory(Long userId, LocalDate from, LocalDate to) {
        return transactions.sumExpensesByCategory(userId, from, to);
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
