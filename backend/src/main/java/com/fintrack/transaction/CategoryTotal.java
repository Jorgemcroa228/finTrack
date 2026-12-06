package com.fintrack.transaction;

import java.math.BigDecimal;

/** Sum of the expenses of one category. */
public record CategoryTotal(String category, BigDecimal total) {
}
