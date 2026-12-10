package com.fintrack.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.category.Category;
import com.fintrack.category.CategoryRepository;
import com.fintrack.category.TransactionType;
import com.fintrack.common.ApiException;
import com.fintrack.notification.ExpenseCreatedEvent;
import com.fintrack.wallet.Wallet;
import com.fintrack.wallet.WalletRepository;
import com.fintrack.transaction.TransactionDtos.TransactionRequest;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;

@Service
public class TransactionService {

    static final String NOT_FOUND = "Movimiento no encontrado";
    static final String WRONG_CATEGORY = "La categoría no corresponde al tipo de movimiento";
    static final String BAD_RANGE = "La fecha inicial no puede ser posterior a la final";
    public static final String INSUFFICIENT_BALANCE = "Saldo insuficiente en la billetera";

    private final TransactionRepository transactions;
    private final CategoryRepository categories;
    private final WalletRepository wallets;
    private final ApplicationEventPublisher events;

    public TransactionService(TransactionRepository transactions, CategoryRepository categories,
            WalletRepository wallets, ApplicationEventPublisher events) {
        this.transactions = transactions;
        this.categories = categories;
        this.wallets = wallets;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(Long userId, TransactionType type, LocalDate from, LocalDate to) {
        checkRange(from, to);
        return transactions.search(userId, type, from, to).stream().map(TransactionResponse::from).toList();
    }

    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest request) {
        return save(userId, request, null);
    }

    /**
     * Creates a movement inside a wallet (spec 011). The caller (WalletService) has already
     * locked the wallet, checked its password and that an expense fits in the balance.
     */
    @Transactional
    public TransactionResponse createInWallet(Long userId, Wallet wallet, TransactionRequest request) {
        return save(userId, request, wallet);
    }

    /** Wallet balance = its incomes - its expenses (spec 011). */
    @Transactional(readOnly = true)
    public BigDecimal walletBalance(Long walletId) {
        return transactions.sumByWallet(walletId, TransactionType.INCOME)
            .subtract(transactions.sumByWallet(walletId, TransactionType.EXPENSE));
    }

    private TransactionResponse save(Long userId, TransactionRequest request, Wallet wallet) {
        Category category = categoryFor(request);
        Transaction transaction = new Transaction(userId, request.type(), wallet);
        transaction.update(request.description().trim(), request.amount(), request.date(), category);
        Transaction saved = transactions.save(transaction);
        if (saved.getType() == TransactionType.EXPENSE) {
            events.publishEvent(new ExpenseCreatedEvent(userId, saved.getDescription(), saved.getAmount(),
                category.getName(), saved.getTransactionDate()));
        }
        return TransactionResponse.from(saved);
    }

    /** Another user's transaction answers 404, so its existence is not revealed. */
    @Transactional
    public TransactionResponse update(Long userId, Long id, TransactionRequest request) {
        Transaction transaction = owned(userId, id);
        if (transaction.getType() != request.type()) {
            throw ApiException.badRequest("No se puede cambiar el tipo de un movimiento");
        }
        Category category = categoryFor(request);
        BigDecimal newSigned = request.type() == TransactionType.INCOME ? request.amount() : request.amount().negate();
        checkWalletStaysPositive(userId, transaction, newSigned);
        transaction.update(request.description().trim(), request.amount(), request.date(), category);
        return TransactionResponse.from(transaction);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Transaction transaction = owned(userId, id);
        checkWalletStaysPositive(userId, transaction, BigDecimal.ZERO);
        transactions.delete(transaction);
    }

    /**
     * A wallet can never go negative (spec 011): editing or deleting one of its movements is
     * rejected if the balance would drop below 0. The wallet row is locked while checking.
     */
    private void checkWalletStaysPositive(Long userId, Transaction transaction, BigDecimal newSignedAmount) {
        if (transaction.getWallet() == null) {
            return;
        }
        Long walletId = transaction.getWallet().getId();
        wallets.findByIdAndUserIdForUpdate(walletId, userId).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        BigDecimal after = walletBalance(walletId).subtract(transaction.signedAmount()).add(newSignedAmount);
        if (after.signum() < 0) {
            throw ApiException.badRequest(INSUFFICIENT_BALANCE);
        }
    }

    static void checkRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw ApiException.badRequest(BAD_RANGE);
        }
    }

    private Transaction owned(Long userId, Long id) {
        return transactions.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    private Category categoryFor(TransactionRequest request) {
        Category category = categories.findById(request.categoryId())
            .orElseThrow(() -> ApiException.badRequest(WRONG_CATEGORY));
        if (category.getType() != request.type()) {
            throw ApiException.badRequest(WRONG_CATEGORY);
        }
        return category;
    }
}
