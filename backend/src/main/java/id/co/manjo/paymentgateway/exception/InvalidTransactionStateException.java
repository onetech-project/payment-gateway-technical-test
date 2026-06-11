package id.co.manjo.paymentgateway.exception;

import id.co.manjo.paymentgateway.entity.TransactionStatus;

/**
 * Thrown when a payment callback tries to move a transaction into a different
 * terminal state than it already holds (→ HTTP 409). Guards against a settled
 * (e.g. PAID) transaction being flipped to FAILED/EXPIRED by a later callback.
 */
public class InvalidTransactionStateException extends RuntimeException {
    public InvalidTransactionStateException(TransactionStatus current, TransactionStatus requested) {
        super("Transaction is already " + current + " and cannot transition to " + requested);
    }
}
