-- Core transactions table for the Manjo QRIS payment gateway.
-- Required fields per spec: merchant_id, amount, trx_id, partner_reference_number,
-- reference_number, status, transaction_date, paid_date.
-- Extra (nullable) columns mirror the Web "Merchant Status Tracker" table screenshot.

CREATE TABLE transactions (
    id                        UUID PRIMARY KEY,
    merchant_id               VARCHAR(64)  NOT NULL,
    merchant_name             VARCHAR(128),
    trx_id                    VARCHAR(64),
    partner_reference_number  VARCHAR(128) NOT NULL UNIQUE,
    reference_number          VARCHAR(64)  NOT NULL UNIQUE,
    amount_value              NUMERIC(18, 2) NOT NULL,
    currency                  VARCHAR(3)   NOT NULL DEFAULT 'IDR',
    status                    VARCHAR(16)  NOT NULL,
    qr_content                TEXT,
    -- Display-only fields shown in the merchant tracker table
    mpan                      VARCHAR(32),
    cpan                      VARCHAR(32),
    issuer                    VARCHAR(64),
    cust_ref_no               VARCHAR(64),
    rrn                       VARCHAR(64),
    transaction_date          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    paid_date                 TIMESTAMPTZ,
    created_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_transactions_merchant_id ON transactions (merchant_id);
CREATE INDEX idx_transactions_status      ON transactions (status);
CREATE INDEX idx_transactions_trx_id      ON transactions (trx_id);

-- Monotonic sequence used to mint reference numbers like A0000000577.
CREATE SEQUENCE reference_number_seq START WITH 578 INCREMENT BY 1;
