package com.fintrack.assistant;

import static com.fintrack.TestData.category;
import static com.fintrack.TestData.transaction;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fintrack.category.Category;
import com.fintrack.category.CategoryRepository;
import com.fintrack.category.TransactionType;
import com.fintrack.dashboard.DashboardDtos.BalanceSummary;
import com.fintrack.dashboard.DashboardService;
import com.fintrack.transaction.CategoryTotal;
import com.fintrack.transaction.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class AssistantToolsTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 31);
    private final Category food = category(4, "Alimentación", TransactionType.EXPENSE);

    @Mock
    private DashboardService dashboard;
    @Mock
    private CategoryRepository categories;
    @Mock
    private TransactionRepository transactions;

    private AssistantTools tools;

    @BeforeEach
    void setUp() {
        tools = new AssistantTools(dashboard, categories, transactions);
    }

    @Test
    void declaresTheTwoTools() {
        assertThat(tools.declarations()).extracting(d -> d.get("name"))
            .containsExactly("getBalance", "getExpensesByCategory");
    }

    @Test
    void getBalanceUsesTheGivenUserAndRange() {
        when(dashboard.balance(7L, FROM, TO)).thenReturn(new BalanceSummary(new BigDecimal("5000.00"),
            new BigDecimal("3200.50"), new BigDecimal("1799.50"), FROM, TO));

        Map<String, Object> result = tools.execute(7L, "getBalance", Map.of("from", "2026-12-01", "to", "2026-12-31"));

        assertThat(result).containsEntry("balance", "1799.50").containsEntry("totalIncome", "5000.00")
            .containsEntry("from", "2026-12-01");
    }

    @Test
    void argumentsCannotChangeTheUser() {
        when(dashboard.balance(7L, null, null)).thenReturn(new BalanceSummary(BigDecimal.ONE, BigDecimal.ZERO,
            BigDecimal.ONE, null, null));

        tools.execute(7L, "getBalance", Map.of("userId", 8, "user_id", "8"));

        verify(dashboard).balance(7L, null, null);
        verify(dashboard, never()).balance(eq(8L), any(), any());
    }

    @Test
    void getExpensesByCategoryGroupsTheUserExpenses() {
        when(dashboard.expensesByCategory(7L, null, null)).thenReturn(List.of(
            new CategoryTotal("Vivienda", new BigDecimal("1500.00")), new CategoryTotal("Alimentación", new BigDecimal("300.00"))));

        Map<String, Object> result = tools.execute(7L, "getExpensesByCategory", Map.of());

        assertThat((List<?>) result.get("categories")).hasSize(2);
        assertThat(result).doesNotContainKey("expenses");
    }

    @Test
    void aCategoryFilterIgnoresAccentsAndListsThoseExpenses() {
        when(dashboard.expensesByCategory(7L, null, null)).thenReturn(List.of());
        when(categories.findByTypeOrderByIdAsc(TransactionType.EXPENSE)).thenReturn(List.of(food));
        when(transactions.findExpensesOfCategory(eq(7L), eq(4L), eq(null), eq(null), any()))
            .thenReturn(List.of(transaction(3, 7, food, "Mercado", "120.50", FROM)));

        Map<String, Object> result = tools.execute(7L, "getExpensesByCategory", Map.of("category", "alimentacion"));

        assertThat(result).containsEntry("category", "Alimentación");
        assertThat((List<?>) result.get("expenses")).singleElement()
            .isEqualTo(Map.of("description", "Mercado", "amount", "120.50", "date", "2026-12-01"));
    }

    @Test
    void anUnknownCategoryReturnsAnErrorEntryNotAnException() {
        when(dashboard.expensesByCategory(7L, null, null)).thenReturn(List.of());
        when(categories.findByTypeOrderByIdAsc(TransactionType.EXPENSE)).thenReturn(List.of(food));

        Map<String, Object> result = tools.execute(7L, "getExpensesByCategory", Map.of("category", "Viajes"));

        assertThat(result).containsKey("error");
        verify(transactions, never()).findExpensesOfCategory(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void badDatesAndUnknownToolsReturnErrors() {
        assertThat(tools.execute(7L, "getBalance", Map.of("from", "ayer"))).containsKey("error");
        assertThat(tools.execute(7L, "getBalance", Map.of("from", "2026-12-31", "to", "2026-12-01"))).containsKey("error");
        assertThat(tools.execute(7L, "deleteEverything", Map.of())).containsKey("error");
    }
}
