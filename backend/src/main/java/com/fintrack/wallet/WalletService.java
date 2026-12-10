package com.fintrack.wallet;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.category.TransactionType;
import com.fintrack.common.ApiException;
import com.fintrack.transaction.TransactionDtos.TransactionRequest;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;
import com.fintrack.transaction.TransactionRepository;
import com.fintrack.transaction.TransactionService;
import com.fintrack.wallet.WalletDtos.CreateWalletRequest;
import com.fintrack.wallet.WalletDtos.WalletDetail;
import com.fintrack.wallet.WalletDtos.WalletMovementRequest;
import com.fintrack.wallet.WalletDtos.WalletMovementResponse;
import com.fintrack.wallet.WalletDtos.WalletSummary;

@Service
public class WalletService {

    /** Movements shown in the wallet history (spec 011). */
    public static final int HISTORY_SIZE = 10;

    static final String NOT_FOUND = "Billetera no encontrada";
    static final String WRONG_PASSWORD = "Contraseña de la billetera incorrecta";

    private final WalletRepository wallets;
    private final PasswordEncoder encoder;
    private final TransactionService transactionService;
    private final TransactionRepository transactions;

    public WalletService(WalletRepository wallets, PasswordEncoder encoder, TransactionService transactionService,
            TransactionRepository transactions) {
        this.wallets = wallets;
        this.encoder = encoder;
        this.transactionService = transactionService;
        this.transactions = transactions;
    }

    @Transactional(readOnly = true)
    public List<WalletSummary> list(Long userId) {
        return wallets.findByUserIdOrderByNameAsc(userId).stream().map(WalletSummary::from).toList();
    }

    @Transactional
    public WalletSummary create(Long userId, CreateWalletRequest request) {
        String name = request.name().trim();
        if (wallets.existsByUserIdAndName(userId, name)) {
            throw ApiException.conflict("Ya tienes una billetera con ese nombre");
        }
        Wallet wallet = wallets.save(new Wallet(userId, name, encoder.encode(request.password())));
        return WalletSummary.from(wallet);
    }

    /** Another user's wallet answers 404, so its existence is not revealed. */
    @Transactional(readOnly = true)
    public WalletDetail unlock(Long userId, Long walletId, String password) {
        Wallet wallet = wallets.findByIdAndUserId(walletId, userId)
            .orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        checkPassword(wallet, password);
        return detail(wallet);
    }

    /**
     * Adds money (INCOME) or an expense (EXPENSE) to a wallet (spec 011). The wallet row stays
     * locked until the end, so two expenses at the same time cannot overdraw it.
     */
    @Transactional
    public WalletMovementResponse addMovement(Long userId, Long walletId, WalletMovementRequest request) {
        Wallet wallet = wallets.findByIdAndUserIdForUpdate(walletId, userId)
            .orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        checkPassword(wallet, request.password());
        TransactionRequest movement = request.toTransactionRequest();
        if (movement.type() == TransactionType.EXPENSE
                && transactionService.walletBalance(walletId).subtract(movement.amount()).signum() < 0) {
            throw ApiException.badRequest(TransactionService.INSUFFICIENT_BALANCE);
        }
        TransactionResponse created = transactionService.createInWallet(userId, wallet, movement);
        return new WalletMovementResponse(detail(wallet), created);
    }

    private void checkPassword(Wallet wallet, String password) {
        if (!encoder.matches(password, wallet.getPasswordHash())) {
            throw ApiException.forbidden(WRONG_PASSWORD);
        }
    }

    private WalletDetail detail(Wallet wallet) {
        BigDecimal balance = transactionService.walletBalance(wallet.getId());
        List<TransactionResponse> movements = transactions
            .findByWalletIdOrderByTransactionDateDescIdDesc(wallet.getId(), PageRequest.of(0, HISTORY_SIZE))
            .stream().map(TransactionResponse::from).toList();
        return new WalletDetail(wallet.getId(), wallet.getName(), balance, movements,
            transactions.countByWalletId(wallet.getId()));
    }
}
