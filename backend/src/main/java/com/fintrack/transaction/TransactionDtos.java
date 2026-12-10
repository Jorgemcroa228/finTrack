package com.fintrack.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fintrack.category.TransactionType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public final class TransactionDtos {

    private TransactionDtos() {
    }

    public record TransactionRequest(
        @NotNull TransactionType type,
        @NotBlank @Size(max = 255) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount,
        @NotNull @PastOrPresent LocalDate date,
        @NotNull Long categoryId) {
    }

    public record CategoryRef(Long id, String name) {
    }

    /** Wallet a movement belongs to (spec 011); only id and name, never the balance. */
    public record WalletRef(Long id, String name) {
    }

    /** wallet is null for a plain income/expense. */
    public record TransactionResponse(
        Long id, String description, BigDecimal amount, TransactionType type, LocalDate date, CategoryRef category,
        WalletRef wallet) {

        public static TransactionResponse from(Transaction t) {
            WalletRef wallet = t.getWallet() == null ? null : new WalletRef(t.getWallet().getId(), t.getWallet().getName());
            return new TransactionResponse(t.getId(), t.getDescription(), t.getAmount(), t.getType(),
                t.getTransactionDate(), new CategoryRef(t.getCategory().getId(), t.getCategory().getName()), wallet);
        }
    }
}
