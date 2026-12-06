package com.fintrack.notification;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.fintrack.user.UserRepository;

/**
 * Sends the emails only after the data is committed, on another thread,
 * so the HTTP response never waits for the Worker.
 */
@Component
public class NotificationListener {

    private final NotificationClient client;
    private final UserRepository users;

    public NotificationListener(NotificationClient client, UserRepository users) {
        this.client = client;
        this.users = users;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRegistered(UserRegisteredEvent event) {
        client.sendWelcome(event.email(), event.name());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExpenseCreated(ExpenseCreatedEvent event) {
        users.findById(event.userId()).ifPresent(user -> client.sendNewExpense(user.getEmail(), user.getName(),
            event.description(), event.amount(), event.category(), event.date()));
    }
}
