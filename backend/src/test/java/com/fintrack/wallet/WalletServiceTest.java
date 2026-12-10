package com.fintrack.wallet;

import static com.fintrack.TestData.category;
import static com.fintrack.TestData.walletTransaction;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import com.fintrack.TestData;
import com.fintrack.category.Category;
import com.fintrack.category.TransactionType;
import com.fintrack.common.ApiException;
import com.fintrack.transaction.Transaction;
import com.fintrack.transaction.TransactionDtos.CategoryRef;
import com.fintrack.transaction.TransactionDtos.TransactionRequest;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;
import com.fintrack.transaction.TransactionDtos.WalletRef;
import com.fintrack.transaction.TransactionRepository;
import com.fintrack.transaction.TransactionService;
import com.fintrack.wallet.WalletDtos.CreateWalletRequest;
import com.fintrack.wallet.WalletDtos.WalletDetail;
import com.fintrack.wallet.WalletDtos.WalletMovementRequest;
import com.fintrack.wallet.WalletDtos.WalletMovementResponse;
import com.fintrack.wallet.WalletDtos.WalletSummary;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);
    private final Category salary = category(1, "Salario", TransactionType.INCOME);
    private final Category food = category(4, "Alimentación", TransactionType.EXPENSE);

    @Mock
    private WalletRepository wallets;
    @Mock
    private TransactionService transactionService;
    @Mock
    private TransactionRepository transactions;

    private WalletService service;
    private Wallet savings;

    @BeforeEach
    void setUp() {
        service = new WalletService(wallets, TestData.ENCODER, transactionService, transactions);
        savings = TestData.wallet(5L, 1L, "Ahorros", "walletpass");
    }

    private void history(List<Transaction> movements, long total) {
        when(transactions.findByWalletIdOrderByTransactionDateDescIdDesc(eq(5L), any(Pageable.class)))
            .thenReturn(movements);
        when(transactions.countByWalletId(5L)).thenReturn(total);
    }

    private static WalletMovementRequest movement(String password, TransactionType type, String amount, long categoryId) {
        return new WalletMovementRequest(password, type, "Movimiento", new BigDecimal(amount), DAY, categoryId);
    }

    private static TransactionResponse response(long id, TransactionType type, String amount) {
        return new TransactionResponse(id, "Movimiento", new BigDecimal(amount), type, DAY, new CategoryRef(4L, "x"),
            new WalletRef(5L, "Ahorros"));
    }

    // ---- Create, list (spec 001) ----

    @Test
    void createStoresTheHashedPassword() {
        when(wallets.existsByUserIdAndName(1L, "Ahorros")).thenReturn(false);
        when(wallets.save(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(1L, new CreateWalletRequest(" Ahorros ", "walletpass"));

        ArgumentCaptor<Wallet> saved = ArgumentCaptor.forClass(Wallet.class);
        verify(wallets).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(1L);
        assertThat(saved.getValue().getName()).isEqualTo("Ahorros");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("walletpass");
        assertThat(TestData.ENCODER.matches("walletpass", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void repeatedNameIsConflict() {
        when(wallets.existsByUserIdAndName(1L, "Ahorros")).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, new CreateWalletRequest("Ahorros", "walletpass")))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(wallets, never()).save(any());
    }

    @Test
    void listReturnsOnlyIdAndName() {
        when(wallets.findByUserIdOrderByNameAsc(1L)).thenReturn(List.of(savings));

        assertThat(service.list(1L)).containsExactly(new WalletSummary(5L, "Ahorros"));
    }

    // ---- Unlock: computed balance and history (spec 011) ----

    @Test
    void unlockReturnsTheComputedBalanceAndTheHistory() {
        when(wallets.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(savings));
        when(transactionService.walletBalance(5L)).thenReturn(new BigDecimal("380000.00"));
        history(List.of(
            walletTransaction(9, 1, savings, food, "Mercado", "120000.00", DAY),
            walletTransaction(8, 1, savings, salary, "Salario", "500000.00", DAY.minusDays(1))), 2);

        WalletDetail detail = service.unlock(1L, 5L, "walletpass");

        assertThat(detail.balance()).isEqualByComparingTo("380000.00");
        assertThat(detail.movements()).extracting(TransactionResponse::id).containsExactly(9L, 8L);
        assertThat(detail.movements().get(0).wallet()).isEqualTo(new WalletRef(5L, "Ahorros"));
        assertThat(detail.totalMovements()).isEqualTo(2);
    }

    @Test
    void historyAsksForTheLatestTenAndReportsTheRealTotal() {
        when(wallets.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(savings));
        when(transactionService.walletBalance(5L)).thenReturn(BigDecimal.ZERO);
        List<Transaction> ten = IntStream.range(0, WalletService.HISTORY_SIZE)
            .mapToObj(i -> walletTransaction(20 - i, 1, savings, salary, "S", "1.00", DAY)).toList();
        history(ten, 12);

        WalletDetail detail = service.unlock(1L, 5L, "walletpass");

        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(transactions).findByWalletIdOrderByTransactionDateDescIdDesc(eq(5L), page.capture());
        assertThat(page.getValue().getPageNumber()).isZero();
        assertThat(page.getValue().getPageSize()).isEqualTo(10);
        assertThat(detail.movements()).hasSize(10);
        assertThat(detail.totalMovements()).isEqualTo(12);
    }

    @Test
    void unlockWithWrongPasswordIsForbidden() {
        when(wallets.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(savings));

        assertThatThrownBy(() -> service.unlock(1L, 5L, "wrong-pass"))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(transactionService, never()).walletBalance(any());
    }

    @Test
    void walletOfAnotherUserIsNotFound() {
        when(wallets.findByIdAndUserId(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.unlock(2L, 5L, "walletpass"))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ---- Add money / add expense (spec 011) ----

    @Test
    void addMoneyCreatesAnIncomeInTheLockedWallet() {
        when(wallets.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(savings));
        when(transactionService.createInWallet(eq(1L), eq(savings), any()))
            .thenReturn(response(9, TransactionType.INCOME, "500000.00"));
        when(transactionService.walletBalance(5L)).thenReturn(new BigDecimal("500000.00"));
        history(List.of(walletTransaction(9, 1, savings, salary, "Movimiento", "500000.00", DAY)), 1);

        WalletMovementResponse result = service.addMovement(1L, 5L, movement("walletpass", TransactionType.INCOME, "500000.00", 1));

        ArgumentCaptor<TransactionRequest> sent = ArgumentCaptor.forClass(TransactionRequest.class);
        verify(transactionService).createInWallet(eq(1L), eq(savings), sent.capture());
        assertThat(sent.getValue().type()).isEqualTo(TransactionType.INCOME);
        assertThat(sent.getValue().amount()).isEqualByComparingTo("500000.00");
        assertThat(sent.getValue().categoryId()).isEqualTo(1L);
        assertThat(result.wallet().balance()).isEqualByComparingTo("500000.00");
        assertThat(result.wallet().movements()).extracting(TransactionResponse::id).containsExactly(9L);
        assertThat(result.transaction().id()).isEqualTo(9L);
    }

    @Test
    void addExpenseWithinTheBalance() {
        when(wallets.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(savings));
        when(transactionService.walletBalance(5L))
            .thenReturn(new BigDecimal("500000.00"), new BigDecimal("380000.00"));
        when(transactionService.createInWallet(eq(1L), eq(savings), any()))
            .thenReturn(response(10, TransactionType.EXPENSE, "120000.00"));
        history(List.of(), 2);

        WalletMovementResponse result = service.addMovement(1L, 5L, movement("walletpass", TransactionType.EXPENSE, "120000.00", 4));

        assertThat(result.wallet().balance()).isEqualByComparingTo("380000.00");
    }

    @Test
    void anExpenseThatEmptiesTheWalletExactlyIsAllowed() {
        when(wallets.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(savings));
        when(transactionService.walletBalance(5L)).thenReturn(new BigDecimal("380000.00"), BigDecimal.ZERO);
        when(transactionService.createInWallet(eq(1L), eq(savings), any()))
            .thenReturn(response(11, TransactionType.EXPENSE, "380000.00"));
        history(List.of(), 3);

        assertThat(service.addMovement(1L, 5L, movement("walletpass", TransactionType.EXPENSE, "380000.00", 4))
            .wallet().balance()).isEqualByComparingTo("0");
    }

    @Test
    void anExpenseAboveTheBalanceIsRejectedAndNothingIsSaved() {
        when(wallets.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(savings));
        when(transactionService.walletBalance(5L)).thenReturn(new BigDecimal("380000.00"));

        assertThatThrownBy(() -> service.addMovement(1L, 5L, movement("walletpass", TransactionType.EXPENSE, "1000000.00", 4)))
            .isInstanceOf(ApiException.class)
            .hasMessage(TransactionService.INSUFFICIENT_BALANCE)
            .extracting(ex -> ((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(transactionService, never()).createInWallet(any(), any(), any());
    }

    @Test
    void addMovementWithWrongPasswordIsForbiddenAndNothingIsSaved() {
        when(wallets.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(savings));

        assertThatThrownBy(() -> service.addMovement(1L, 5L, movement("wrong-pass", TransactionType.INCOME, "10.00", 1)))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(transactionService, never()).createInWallet(any(), any(), any());
    }

    @Test
    void addMovementToAnotherUsersWalletIsNotFound() {
        when(wallets.findByIdAndUserIdForUpdate(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addMovement(2L, 5L, movement("walletpass", TransactionType.INCOME, "10.00", 1)))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(transactionService, never()).createInWallet(any(), any(), any());
    }

    @Test
    void aWrongCategoryFromTransactionServiceIsPropagated() {
        when(wallets.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(savings));
        when(transactionService.createInWallet(eq(1L), eq(savings), any()))
            .thenThrow(ApiException.badRequest("La categoría no corresponde al tipo de movimiento"));

        assertThatThrownBy(() -> service.addMovement(1L, 5L, movement("walletpass", TransactionType.INCOME, "10.00", 4)))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
