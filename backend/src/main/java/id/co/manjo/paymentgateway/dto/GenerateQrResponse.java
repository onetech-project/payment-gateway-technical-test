package id.co.manjo.paymentgateway.dto;

/**
 * Response body for {@code POST /api/v1/qr/generate} (Task 1A).
 * responseCode/responseMessage are fixed per the spec.
 */
public record GenerateQrResponse(
        String responseCode,
        String responseMessage,
        String referenceNo,
        String partnerReferenceNo,
        String qrContent) {

    public static GenerateQrResponse success(String referenceNo, String partnerReferenceNo, String qrContent) {
        return new GenerateQrResponse("2004700", "Successful", referenceNo, partnerReferenceNo, qrContent);
    }
}
