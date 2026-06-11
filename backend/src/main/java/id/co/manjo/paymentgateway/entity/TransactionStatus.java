package id.co.manjo.paymentgateway.entity;

/**
 * Lifecycle of a QRIS transaction.
 * INITIATED -> (payment callback) -> PAID | FAILED | EXPIRED
 */
public enum TransactionStatus {
    INITIATED,
    PAID,
    FAILED,
    EXPIRED;

    /**
     * Maps the free-text {@code transactionStatusDesc} from the payment callback
     * (e.g. "Success", "Failed", "Expired") onto our internal status.
     */
    public static TransactionStatus fromDescription(String desc) {
        if (desc == null) {
            return FAILED;
        }
        return switch (desc.trim().toLowerCase()) {
            case "success", "paid", "settled" -> PAID;
            case "expired" -> EXPIRED;
            case "pending", "initiated" -> INITIATED;
            default -> FAILED;
        };
    }
}
