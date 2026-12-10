package com.fintrack.wallet;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fintrack.category.TransactionType;
import com.fintrack.transaction.TransactionDtos.TransactionRequest;
import com.fintrack.transaction.TransactionDtos.TransactionResponse;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public final class WalletDtos {

    private WalletDtos() {
    }

    public record CreateWalletRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record UnlockWalletRequest(@NotBlank String password) {
    }

    /** List view: no balance until the wallet is unlocked with its password. */
    public record WalletSummary(Long id, String name) {
        static WalletSummary from(Wallet wallet) {
            return new WalletSummary(wallet.getId(), wallet.getName());
        }
    }

    /**
     * Unlocked wallet: computed balance plus its latest movements (newest first, at most
     * WalletService.HISTORY_SIZE) and how many it has in total (spec 011).
     */
    public record WalletDetail(Long id, String name, BigDecimal balance, List<TransactionResponse> movements,
            long totalMovements) {
    }

    /**
     * "Agregar dinero" (INCOME) or "Agregar gasto" (EXPENSE) in a wallet (spec 011). The wallet
     * password is sent again because the server does not remember that it was unlocked. Same
     * validations as a plain transaction (spec 005).
     */
    public record WalletMovementRequest(
        @NotBlank String password,
        @NotNull TransactionType type,
        @NotBlank @Size(max = 255) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount,
        @NotNull @PastOrPresent LocalDate date,
        @NotNull Long categoryId) {

        TransactionRequest toTransactionRequest() {
            return new TransactionRequest(type, description, amount, date, categoryId);
        }
    }

    /** The wallet after the movement (new balance and history) and the movement itself. */
    public record WalletMovementResponse(WalletDetail wallet, TransactionResponse transaction) {
    }
}
