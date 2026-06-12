-- Concurrency + lifecycle hardening.
--   version    : optimistic-lock column so two concurrent payment callbacks can't both
--                settle the same transaction (see Transaction.@Version).
--   expires_at : when an INITIATED QR stops being payable. Enforced in PaymentService;
--                null means "no expiry" (legacy/seed rows).
ALTER TABLE transactions ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE transactions ADD COLUMN expires_at TIMESTAMPTZ;

-- Backfill an expiry for the one still-open seed row so the demo is consistent.
UPDATE transactions
   SET expires_at = transaction_date + INTERVAL '30 minutes'
 WHERE status = 'INITIATED' AND expires_at IS NULL;
