package id.co.manjo.paymentgateway.dto;

/**
 * Response body for {@code POST /api/v1/qr/payment} (Task 1B).
 */
public record PaymentResponse(
        String responseCode,
        String responseMessage,
        String transactionStatusDesc) {

    public static PaymentResponse success(String transactionStatusDesc) {
        return new PaymentResponse("2005100", "Successful", transactionStatusDesc);
    }
}
