-- V2: Isolated Consumer Account and PCI-DSS CDE Card schemas (database-per-service boundary)
-- Deliberately omits cross-table foreign keys between tbl_accounts and tbl_cards to support
-- Strangler Fig decoupling and Temporal compensating transactions (LLD Section 2).

CREATE TABLE IF NOT EXISTS tbl_accounts (
    account_id UUID PRIMARY KEY,
    account_number VARCHAR(34) NOT NULL UNIQUE,
    customer_token VARCHAR(128) NOT NULL,
    balance NUMERIC(19, 4) NOT NULL DEFAULT 0.0000,
    currency CHAR(3) NOT NULL DEFAULT 'AED',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_accounts_currency_len CHECK (char_length(currency) = 3),
    CONSTRAINT chk_accounts_status CHECK (status IN ('ACTIVE', 'FROZEN', 'CLOSED'))
);

CREATE INDEX IF NOT EXISTS idx_tbl_accounts_customer_token ON tbl_accounts (customer_token);

CREATE TABLE IF NOT EXISTS tbl_cards (
    card_id UUID PRIMARY KEY,
    card_token CHAR(64) NOT NULL UNIQUE,
    masked_pan VARCHAR(32) NOT NULL,
    account_ref_id UUID NOT NULL,
    daily_limit NUMERIC(19, 4) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'AED',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_cards_token_hex CHECK (card_token ~ '^[0-9a-fA-F]{64}$'),
    CONSTRAINT chk_cards_limit_positive CHECK (daily_limit > 0),
    CONSTRAINT chk_cards_status CHECK (status IN ('ACTIVE', 'BLOCKED', 'EXPIRED'))
);

CREATE INDEX IF NOT EXISTS idx_tbl_cards_account_ref ON tbl_cards (account_ref_id);

CREATE TABLE IF NOT EXISTS tbl_card_authorizations (
    transaction_id VARCHAR(64) PRIMARY KEY,
    card_token CHAR(64) NOT NULL,
    merchant_id VARCHAR(64) NOT NULL,
    amount NUMERIC(19, 4) NOT NULL,
    currency CHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    auth_code VARCHAR(32),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_card_auth_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_card_auth_status CHECK (status IN ('INITIATED', 'FUNDS_RESERVED', 'APPROVED', 'DECLINED', 'COMPENSATING_ROLLBACK', 'REVERSED'))
);

CREATE INDEX IF NOT EXISTS idx_tbl_card_auth_token_created ON tbl_card_authorizations (card_token, created_at DESC);
