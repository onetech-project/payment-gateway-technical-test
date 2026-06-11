package id.co.manjo.paymentgateway.exception;

/** Thrown when partnerReferenceNo has already been used (→ HTTP 409). */
public class DuplicatePartnerReferenceException extends RuntimeException {
    public DuplicatePartnerReferenceException(String partnerReferenceNo) {
        super("Duplicate partnerReferenceNo: " + partnerReferenceNo);
    }
}
