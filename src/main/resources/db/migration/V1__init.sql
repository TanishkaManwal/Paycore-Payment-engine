-- ============================================================================
-- V1__init.sql  —  Wallet service schema
--
-- Design notes (the stuff an interviewer will ask about):
--   * Money is stored as NUMERIC(19,2), never float/double. Floats lose pennies.
--   * The ledger is APPEND-ONLY. We never UPDATE or DELETE a ledger_entry.
--     Corrections happen via new (reversal) entries -> immutable audit trail.
--   * Every transaction's entries must net to zero (sum of credits = sum of
--     debits). That invariant is what makes this "double-entry".
-- ============================================================================

-- ---------- Users ----------
CREATE TABLE users (
                       id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       email         VARCHAR(255) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       full_name     VARCHAR(255) NOT NULL,
                       role          VARCHAR(32)  NOT NULL DEFAULT 'USER',
                       created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------- Accounts (wallets + system accounts) ----------
-- account_type drives behaviour:
--   USER_WALLET       - belongs to a user, cannot go negative
--   EXTERNAL_CLEARING - represents money entering/leaving the platform (bank rail)
--   PLATFORM_REVENUE  - where commission lands
CREATE TABLE accounts (
                          id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          owner_id     BIGINT      REFERENCES users(id),     -- NULL for system accounts
                          account_type VARCHAR(32) NOT NULL,
                          currency     VARCHAR(3)  NOT NULL DEFAULT 'INR',
    -- Cached/materialised balance. Kept in sync with the ledger inside the same
    -- DB transaction. We could derive it by SUM()ing the ledger every time, but
    -- caching it is O(1) reads. The trade-off (and how we keep it consistent)
    -- is a great thing to explain in an interview.
                          balance      NUMERIC(19,2) NOT NULL DEFAULT 0,
    -- Optimistic-locking version. Hibernate bumps this on every update; a stale
    -- write throws OptimisticLockException. Defence-in-depth alongside the
    -- pessimistic row locks we take during transfers.
                          version      BIGINT      NOT NULL DEFAULT 0,
                          created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_accounts_owner ON accounts(owner_id);

-- A user has at most one wallet per currency.
CREATE UNIQUE INDEX uq_user_wallet
    ON accounts(owner_id, currency)
    WHERE account_type = 'USER_WALLET';

-- ---------- Transactions (the business-level event) ----------
-- A transaction groups the ledger entries that move together. It also carries
-- the lifecycle state and the idempotency linkage.
CREATE TABLE transactions (
                              id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              reference       UUID        NOT NULL UNIQUE,           -- public-facing id
                              type            VARCHAR(32) NOT NULL,                  -- TOPUP/TRANSFER/PAYMENT/REVERSAL
                              status          VARCHAR(32) NOT NULL,                  -- PENDING/COMPLETED/FAILED/REVERSED
                              amount          NUMERIC(19,2) NOT NULL,                -- gross amount, for display
                              description     VARCHAR(512),
                              reverses_id     BIGINT      REFERENCES transactions(id), -- set on REVERSALs
                              created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_tx_reference ON transactions(reference);

-- ---------- Ledger entries (the money movement; append-only) ----------
CREATE TABLE ledger_entries (
                                id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                transaction_id BIGINT       NOT NULL REFERENCES transactions(id),
                                account_id     BIGINT       NOT NULL REFERENCES accounts(id),
                                direction      VARCHAR(8)   NOT NULL,                 -- DEBIT or CREDIT
                                amount         NUMERIC(19,2) NOT NULL CHECK (amount > 0),
                                created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_ledger_account ON ledger_entries(account_id);
CREATE INDEX idx_ledger_tx ON ledger_entries(transaction_id);

-- ---------- Idempotency ----------
-- Client sends an Idempotency-Key header on money-moving requests. We store it
-- with a UNIQUE constraint. A retried request with the same key returns the
-- original transaction instead of executing twice. The unique index is what
-- makes this safe even if two identical requests race.
CREATE TABLE idempotency_records (
                                     id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     idem_key       VARCHAR(255) NOT NULL UNIQUE,
                                     transaction_id BIGINT       NOT NULL REFERENCES transactions(id),
                                     created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ============================================================================
-- Seed system accounts. These are referenced by id in code via account_type,
-- so we look them up by type rather than hardcoding ids.
-- ============================================================================
INSERT INTO accounts (owner_id, account_type, currency, balance)
VALUES (NULL, 'EXTERNAL_CLEARING', 'INR', 0),
       (NULL, 'PLATFORM_REVENUE',  'INR', 0);