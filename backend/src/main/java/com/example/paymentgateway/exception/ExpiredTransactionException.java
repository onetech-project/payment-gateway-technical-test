package com.example.paymentgateway.exception;

/**
 * Thrown when a payment callback arrives for a transaction whose payment window has
 * already lapsed (→ HTTP 409). The transaction is moved to EXPIRED and the callback rejected.
 */
public class ExpiredTransactionException extends RuntimeException {
    public ExpiredTransactionException(String referenceNo) {
        super("Transaction " + referenceNo + " has expired and can no longer be paid");
    }
}
