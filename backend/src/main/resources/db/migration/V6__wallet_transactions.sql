-- Spec 011: a transaction may belong to a wallet; the wallet balance is computed
-- from its transactions (income - expense) instead of being stored.

-- Guard: wallets.balance could never change before this spec, so it must be 0
-- everywhere. If not, the CHECK below fails and the migration stops before
-- dropping the column (no data is lost).
CREATE TEMPORARY TABLE v6_balance_guard (non_zero_wallets INT NOT NULL, CONSTRAINT ck_v6_all_zero CHECK (non_zero_wallets = 0));
INSERT INTO v6_balance_guard SELECT COUNT(*) FROM wallets WHERE balance <> 0;
DROP TEMPORARY TABLE v6_balance_guard;

ALTER TABLE transactions ADD COLUMN wallet_id BIGINT NULL;
ALTER TABLE transactions ADD CONSTRAINT fk_transactions_wallet
    FOREIGN KEY (wallet_id) REFERENCES wallets (id) ON DELETE CASCADE;
CREATE INDEX ix_transactions_wallet_date ON transactions (wallet_id, transaction_date);

ALTER TABLE wallets DROP COLUMN balance;
