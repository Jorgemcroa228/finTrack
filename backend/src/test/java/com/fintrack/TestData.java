package com.fintrack;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.util.ReflectionTestUtils;

import com.fintrack.category.Category;
import com.fintrack.category.TransactionType;
import com.fintrack.transaction.Transaction;
import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.wallet.Wallet;

public final class TestData {

    /** Low cost factor: real BCrypt behaviour, fast tests. */
    public static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    private TestData() {
    }

    public static User user(long id, String email, String rawPassword, Role role) {
        User user = new User("User " + id, email, ENCODER.encode(rawPassword), role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static Wallet wallet(long id, long userId, String name, String rawPassword) {
        Wallet wallet = new Wallet(userId, name, ENCODER.encode(rawPassword));
        ReflectionTestUtils.setField(wallet, "id", id);
        return wallet;
    }

    public static Category category(long id, String name, TransactionType type) {
        Category category = new Category(name, type);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    public static Transaction transaction(long id, long userId, Category category, String description, String amount,
            LocalDate date) {
        Transaction transaction = new Transaction(userId, category.getType());
        transaction.update(description, new BigDecimal(amount), date, category);
        ReflectionTestUtils.setField(transaction, "id", id);
        return transaction;
    }

    /** A movement added to a wallet (spec 011). */
    public static Transaction walletTransaction(long id, long userId, Wallet wallet, Category category,
            String description, String amount, LocalDate date) {
        Transaction transaction = new Transaction(userId, category.getType(), wallet);
        transaction.update(description, new BigDecimal(amount), date, category);
        ReflectionTestUtils.setField(transaction, "id", id);
        return transaction;
    }

    /** MockMvc request authenticated as the given user id and role. */
    public static JwtRequestPostProcessor jwtFor(long userId, Role role) {
        return SecurityMockMvcRequestPostProcessors.jwt()
            .jwt(jwt -> jwt.subject(String.valueOf(userId)).claim("role", role.name()))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
