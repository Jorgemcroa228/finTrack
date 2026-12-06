package com.fintrack.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fintrack.TestData;
import com.fintrack.user.Role;
import com.fintrack.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class NotificationListenerTest {

    @Mock
    private NotificationClient client;
    @Mock
    private UserRepository users;
    @InjectMocks
    private NotificationListener listener;

    @Test
    void userRegisteredSendsTheWelcomeEmail() {
        listener.onUserRegistered(new UserRegisteredEvent("ana@mail.com", "Ana"));

        verify(client).sendWelcome("ana@mail.com", "Ana");
    }

    @Test
    void expenseCreatedSendsTheEmailToTheOwner() {
        when(users.findById(7L)).thenReturn(Optional.of(TestData.user(7, "ana@mail.com", "password1", Role.USER)));
        LocalDate day = LocalDate.of(2026, 12, 1);

        listener.onExpenseCreated(new ExpenseCreatedEvent(7L, "Mercado", new BigDecimal("120.50"), "Alimentación", day));

        verify(client).sendNewExpense("ana@mail.com", "User 7", "Mercado", new BigDecimal("120.50"), "Alimentación", day);
    }

    @Test
    void expenseOfADeletedUserSendsNothing() {
        when(users.findById(7L)).thenReturn(Optional.empty());

        listener.onExpenseCreated(new ExpenseCreatedEvent(7L, "Mercado", BigDecimal.TEN, "Alimentación", LocalDate.now()));

        verify(client, never()).sendNewExpense(any(), any(), any(), any(), any(), any());
    }
}
