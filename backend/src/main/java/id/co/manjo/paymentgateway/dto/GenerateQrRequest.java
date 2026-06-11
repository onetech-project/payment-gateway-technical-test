package id.co.manjo.paymentgateway.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for {@code POST /api/v1/qr/generate} (Task 1A).
 * Mirrors the SNAP field names from the spec.
 */
public class GenerateQrRequest {

    @NotBlank(message = "partnerReferenceNo is required")
    private String partnerReferenceNo;

    @NotBlank(message = "merchantId is required")
    private String merchantId;

    /** Optional merchant-side transaction id. */
    private String trxId;

    @NotNull(message = "amount is required")
    @Valid
    private Amount amount;

    public String getPartnerReferenceNo() {
        return partnerReferenceNo;
    }

    public void setPartnerReferenceNo(String partnerReferenceNo) {
        this.partnerReferenceNo = partnerReferenceNo;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    public String getTrxId() {
        return trxId;
    }

    public void setTrxId(String trxId) {
        this.trxId = trxId;
    }

    public Amount getAmount() {
        return amount;
    }

    public void setAmount(Amount amount) {
        this.amount = amount;
    }
}
