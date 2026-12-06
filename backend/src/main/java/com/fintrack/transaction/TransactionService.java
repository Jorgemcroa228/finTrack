package com.fintrack.transaction;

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
import com.fintrack.transaction.TransactionDtos.TransactionRequest;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;

@Service
public class TransactionService {

    static final String NOT_FOUND = "Movimiento no encontrado";
    static final String WRONG_CATEGORY = "La categoría no corresponde al tipo de movimiento";
    static final String BAD_RANGE = "La fecha inicial no puede ser posterior a la final";

    private final TransactionRepository transactions;
    private final CategoryRepository categories;
    private final ApplicationEventPublisher events;

    public TransactionService(TransactionRepository transactions, CategoryRepository categories,
            ApplicationEventPublisher events) {
        this.transactions = transactions;
        this.categories = categories;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> list(Long userId, TransactionType type, LocalDate from, LocalDate to) {
        checkRange(from, to);
        return transactions.search(userId, type, from, to).stream().map(TransactionResponse::from).toList();
    }

    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest request) {
        Category category = categoryFor(request);
        Transaction transaction = new Transaction(userId, request.type());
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
        transaction.update(request.description().trim(), request.amount(), request.date(), categoryFor(request));
        return TransactionResponse.from(transaction);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        transactions.delete(owned(userId, id));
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
