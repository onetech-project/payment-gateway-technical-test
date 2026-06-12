package com.example.paymentgateway.exception;

/** Thrown when amount is missing, non-numeric, or not greater than 0 (→ HTTP 400). */
public class InvalidAmountException extends RuntimeException {
    public InvalidAmountException(String message) {
        super(message);
    }
}
