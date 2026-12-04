CREATE TABLE wallets (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    user_id       BIGINT        NOT NULL,
    name          VARCHAR(100)  NOT NULL,
    password_hash VARCHAR(100)  NOT NULL,
    balance       DECIMAL(15,2) NOT NULL DEFAULT 0,
    created_at    DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_wallets_user_name UNIQUE (user_id, name),
    CONSTRAINT fk_wallets_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
