package com.example.paymentgateway.exception;

/** Thrown when a referenceNo is not present in our system (→ HTTP 404). */
public class TransactionNotFoundException extends RuntimeException {
    public TransactionNotFoundException(String referenceNo) {
        super("Transaction not found: " + referenceNo);
    }
}
