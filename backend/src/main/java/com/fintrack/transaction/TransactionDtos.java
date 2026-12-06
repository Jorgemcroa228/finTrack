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

    public record TransactionResponse(
        Long id, String description, BigDecimal amount, TransactionType type, LocalDate date, CategoryRef category) {

        public static TransactionResponse from(Transaction t) {
            return new TransactionResponse(t.getId(), t.getDescription(), t.getAmount(), t.getType(),
                t.getTransactionDate(), new CategoryRef(t.getCategory().getId(), t.getCategory().getName()));
        }
    }
}
