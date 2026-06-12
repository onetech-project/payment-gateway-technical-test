package com.example.paymentgateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for {@code POST /api/v1/qr/generate} (Task 1A).
 * Mirrors the SNAP field names from the spec. Max lengths match the DB columns so an
 * oversized field returns 400 instead of a 500 from the persistence layer.
 */
public class GenerateQrRequest {

    @Schema(description = "Merchant-side unique reference for this QR request",
            example = "INV-20250725-0001")
    @NotBlank(message = "partnerReferenceNo is required")
    @Size(max = 128, message = "partnerReferenceNo must be at most 128 characters")
    private String partnerReferenceNo;

    @Schema(description = "Merchant identifier registered at the acquirer", example = "M123456789")
    @NotBlank(message = "merchantId is required")
    @Size(max = 64, message = "merchantId must be at most 64 characters")
    private String merchantId;

    /** Optional merchant-side transaction id. */
    @Schema(description = "Optional merchant-side transaction id", example = "TRX-0001")
    @Size(max = 64, message = "trxId must be at most 64 characters")
    private String trxId;

    @Schema(description = "Transaction amount (SNAP object: string value + currency)")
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
