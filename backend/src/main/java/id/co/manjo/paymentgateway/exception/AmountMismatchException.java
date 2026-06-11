package id.co.manjo.paymentgateway.exception;

/**
 * Thrown when a payment callback's amount does not match the stored transaction
 * amount (→ HTTP 400). Prevents settling a transaction for a different value than
 * was originally generated.
 */
public class AmountMismatchException extends RuntimeException {
    public AmountMismatchException(String message) {
        super(message);
    }
}
