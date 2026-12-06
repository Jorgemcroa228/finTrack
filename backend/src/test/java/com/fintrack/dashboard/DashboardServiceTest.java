package com.fintrack.dashboard;

import static com.fintrack.TestData.category;
import static com.fintrack.TestData.transaction;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fintrack.category.Category;
import com.fintrack.category.TransactionType;
import com.fintrack.dashboard.DashboardDtos.BalanceSummary;
import com.fintrack.dashboard.DashboardDtos.DashboardResponse;
import com.fintrack.transaction.CategoryTotal;
import com.fintrack.transaction.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private TransactionRepository transactions;

    private DashboardService service;

    @BeforeEach
    void setUp() {
        service = new DashboardService(transactions);
    }

    @Test
    void balanceIsIncomeMinusExpense() {
        when(transactions.sumAmount(7L, TransactionType.INCOME, null, null)).thenReturn(new BigDecimal("5000.00"));
        when(transactions.sumAmount(7L, TransactionType.EXPENSE, null, null)).thenReturn(new BigDecimal("3200.50"));

        BalanceSummary balance = service.balance(7L, null, null);

        assertThat(balance.totalIncome()).isEqualByComparingTo("5000.00");
        assertThat(balance.totalExpense()).isEqualByComparingTo("3200.50");
        assertThat(balance.balance()).isEqualByComparingTo("1799.50");
    }

    @Test
    void balanceCanBeNegative() {
        when(transactions.sumAmount(7L, TransactionType.INCOME, null, null)).thenReturn(new BigDecimal("100"));
        when(transactions.sumAmount(7L, TransactionType.EXPENSE, null, null)).thenReturn(new BigDecimal("250.25"));

        assertThat(service.balance(7L, null, null).balance()).isEqualByComparingTo("-150.25");
    }

    @Test
    void withoutTransactionsEverythingIsZero() {
        when(transactions.sumAmount(7L, TransactionType.INCOME, null, null)).thenReturn(null);
        when(transactions.sumAmount(7L, TransactionType.EXPENSE, null, null)).thenReturn(BigDecimal.ZERO);
        when(transactions.findTop5ByUserIdOrderByTransactionDateDescIdDesc(7L)).thenReturn(List.of());
        when(transactions.sumExpensesByCategory(7L, null, null)).thenReturn(List.of());

        DashboardResponse summary = service.summary(7L);

        assertThat(summary.balance()).isEqualByComparingTo("0");
        assertThat(summary.recent()).isEmpty();
        assertThat(summary.expensesByCategory()).isEmpty();
    }

    @Test
    void summaryIncludesRecentTransactionsAndExpensesByCategory() {
        Category food = category(4, "Alimentación", TransactionType.EXPENSE);
        LocalDate day = LocalDate.of(2026, 12, 1);
        when(transactions.sumAmount(7L, TransactionType.INCOME, null, null)).thenReturn(new BigDecimal("1000"));
        when(transactions.sumAmount(7L, TransactionType.EXPENSE, null, null)).thenReturn(new BigDecimal("300"));
        when(transactions.findTop5ByUserIdOrderByTransactionDateDescIdDesc(7L))
            .thenReturn(List.of(transaction(3, 7, food, "Mercado", "300.00", day)));
        when(transactions.sumExpensesByCategory(7L, null, null))
            .thenReturn(List.of(new CategoryTotal("Alimentación", new BigDecimal("300.00"))));

        DashboardResponse summary = service.summary(7L);

        assertThat(summary.balance()).isEqualByComparingTo("700");
        assertThat(summary.recent()).singleElement().satisfies(t -> assertThat(t.description()).isEqualTo("Mercado"));
        assertThat(summary.expensesByCategory()).containsExactly(new CategoryTotal("Alimentación", new BigDecimal("300.00")));
    }
}
