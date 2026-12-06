package com.fintrack.notification;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Published when a user records a new expense (not on edits, not for incomes). */
public record ExpenseCreatedEvent(Long userId, String description, BigDecimal amount, String category, LocalDate date) {
}
