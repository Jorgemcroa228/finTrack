package com.fintrack.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fintrack.transaction.CategoryTotal;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    /** Balance = total income - total expense, for an optional date range (null = no limit). */
    public record BalanceSummary(BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal balance,
            LocalDate from, LocalDate to) {
    }

    public record DashboardResponse(BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal balance,
            List<TransactionResponse> recent, List<CategoryTotal> expensesByCategory) {
    }
}
