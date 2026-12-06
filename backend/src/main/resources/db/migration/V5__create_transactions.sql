CREATE TABLE transactions (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    description      VARCHAR(255)  NOT NULL,
    amount           DECIMAL(15,2) NOT NULL,
    type             VARCHAR(10)   NOT NULL,
    transaction_date DATE          NOT NULL,
    user_id          BIGINT        NOT NULL,
    category_id      BIGINT        NOT NULL,
    created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT ck_transactions_amount CHECK (amount > 0),
    CONSTRAINT ck_transactions_type CHECK (type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT fk_transactions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_transactions_category FOREIGN KEY (category_id) REFERENCES categories (id),
    INDEX ix_transactions_user_date (user_id, transaction_date)
);
