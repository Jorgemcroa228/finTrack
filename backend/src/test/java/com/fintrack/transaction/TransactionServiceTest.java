package com.fintrack.transaction;

import static com.fintrack.TestData.category;
import static com.fintrack.TestData.transaction;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import com.fintrack.category.Category;
import com.fintrack.category.CategoryRepository;
import com.fintrack.category.TransactionType;
import com.fintrack.common.ApiException;
import com.fintrack.notification.ExpenseCreatedEvent;
import com.fintrack.transaction.TransactionDtos.TransactionRequest;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);
    private final Category salary = category(1, "Salario", TransactionType.INCOME);
    private final Category food = category(4, "Alimentación", TransactionType.EXPENSE);

    @Mock
    private TransactionRepository transactions;
    @Mock
    private CategoryRepository categories;
    @Mock
    private ApplicationEventPublisher events;

    private TransactionService service;

    @BeforeEach
    void setUp() {
        service = new TransactionService(transactions, categories, events);
    }

    private static TransactionRequest request(TransactionType type, long categoryId) {
        return new TransactionRequest(type, "  Mercado  ", new BigDecimal("120.50"), DAY, categoryId);
    }

    @Test
    void createStoresTheTransactionForTheTokenUser() {
        when(categories.findById(4L)).thenReturn(Optional.of(food));
        when(transactions.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = service.create(7L, request(TransactionType.EXPENSE, 4L));

        ArgumentCaptor<Transaction> saved = ArgumentCaptor.forClass(Transaction.class);
        verify(transactions).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(7L);
        assertThat(saved.getValue().getDescription()).isEqualTo("Mercado");
        assertThat(response.amount()).isEqualByComparingTo("120.50");
        assertThat(response.category().name()).isEqualTo("Alimentación");
    }

    @Test
    void creatingAnExpensePublishesTheEmailEvent() {
        when(categories.findById(4L)).thenReturn(Optional.of(food));
        when(transactions.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(7L, request(TransactionType.EXPENSE, 4L));

        verify(events).publishEvent(new ExpenseCreatedEvent(7L, "Mercado", new BigDecimal("120.50"), "Alimentación", DAY));
    }

    @Test
    void creatingAnIncomeDoesNotPublishTheEmailEvent() {
        when(categories.findById(1L)).thenReturn(Optional.of(salary));
        when(transactions.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(7L, request(TransactionType.INCOME, 1L));

        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void categoryOfTheOtherTypeIsRejected() {
        when(categories.findById(1L)).thenReturn(Optional.of(salary));

        assertThatThrownBy(() -> service.create(7L, request(TransactionType.EXPENSE, 1L)))
            .isInstanceOf(ApiException.class)
            .hasMessage(TransactionService.WRONG_CATEGORY)
            .extracting(ex -> ((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(transactions, never()).save(any());
    }

    @Test
    void unknownCategoryIsRejected() {
        when(categories.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(7L, request(TransactionType.EXPENSE, 99L)))
            .isInstanceOf(ApiException.class)
            .hasMessage(TransactionService.WRONG_CATEGORY);
    }

    @Test
    void updateChangesTheFields() {
        Transaction existing = transaction(3, 7, food, "Viejo", "10.00", DAY.minusDays(3));
        when(transactions.findByIdAndUserId(3L, 7L)).thenReturn(Optional.of(existing));
        when(categories.findById(4L)).thenReturn(Optional.of(food));

        TransactionResponse response = service.update(7L, 3L, request(TransactionType.EXPENSE, 4L));

        assertThat(response.description()).isEqualTo("Mercado");
        assertThat(existing.getAmount()).isEqualByComparingTo("120.50");
        assertThat(existing.getTransactionDate()).isEqualTo(DAY);
    }

    @Test
    void updateCannotChangeTheType() {
        when(transactions.findByIdAndUserId(3L, 7L))
            .thenReturn(Optional.of(transaction(3, 7, food, "Viejo", "10.00", DAY)));

        assertThatThrownBy(() -> service.update(7L, 3L, request(TransactionType.INCOME, 1L)))
            .isInstanceOf(ApiException.class)
            .extracting(ex -> ((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void transactionOfAnotherUserIsNotFoundOnUpdateAndDelete() {
        when(transactions.findByIdAndUserId(3L, 8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(8L, 3L, request(TransactionType.EXPENSE, 4L)))
            .isInstanceOf(ApiException.class)
            .extracting(ex -> ((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThatThrownBy(() -> service.delete(8L, 3L))
            .isInstanceOf(ApiException.class)
            .extracting(ex -> ((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(transactions, never()).delete(any());
    }

    @Test
    void deleteRemovesTheOwnTransaction() {
        Transaction existing = transaction(3, 7, food, "Mercado", "10.00", DAY);
        when(transactions.findByIdAndUserId(3L, 7L)).thenReturn(Optional.of(existing));

        service.delete(7L, 3L);

        verify(transactions).delete(existing);
    }

    @Test
    void listReturnsTheUserTransactionsOfOneType() {
        when(transactions.search(7L, TransactionType.EXPENSE, null, null))
            .thenReturn(List.of(transaction(3, 7, food, "Mercado", "10.00", DAY)));

        assertThat(service.list(7L, TransactionType.EXPENSE, null, null))
            .extracting(TransactionResponse::description).containsExactly("Mercado");
    }

    @Test
    void listRejectsAnInvertedRange() {
        assertThatThrownBy(() -> service.list(7L, TransactionType.EXPENSE, DAY, DAY.minusDays(1)))
            .isInstanceOf(ApiException.class)
            .hasMessage(TransactionService.BAD_RANGE);
    }
}
