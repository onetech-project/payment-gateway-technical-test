package com.example.paymentgateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Request body for {@code POST /api/v1/qr/payment} (Task 1B) — the payment callback.
 */
public class PaymentRequest {

    @Schema(description = "referenceNo returned by /generate for the transaction being settled",
            example = "A0000000001")
    @NotBlank(message = "originalReferenceNo is required")
    @Size(max = 64, message = "originalReferenceNo must be at most 64 characters")
    private String originalReferenceNo;

    @Schema(description = "partnerReferenceNo from the original /generate request",
            example = "INV-20250725-0001")
    @Size(max = 128, message = "originalPartnerReferenceNo must be at most 128 characters")
    private String originalPartnerReferenceNo;

    @Schema(description = "Payment outcome; 'success'/'paid'/'settled' map to PAID, "
            + "'expired' to EXPIRED, anything else to FAILED (case-insensitive)", example = "success")
    @NotBlank(message = "transactionStatusDesc is required")
    @Size(max = 64, message = "transactionStatusDesc must be at most 64 characters")
    private String transactionStatusDesc;

    /** ISO-8601 with offset, e.g. 2025-09-21T09:25:00+07:00. */
    @Schema(description = "Settlement time, ISO-8601 with offset",
            example = "2025-07-25T10:20:00+07:00")
    private OffsetDateTime paidTime;

    @Valid
    private Amount amount;

    public String getOriginalReferenceNo() {
        return originalReferenceNo;
    }

    public void setOriginalReferenceNo(String originalReferenceNo) {
        this.originalReferenceNo = originalReferenceNo;
    }

    public String getOriginalPartnerReferenceNo() {
        return originalPartnerReferenceNo;
    }

    public void setOriginalPartnerReferenceNo(String originalPartnerReferenceNo) {
        this.originalPartnerReferenceNo = originalPartnerReferenceNo;
    }

    public String getTransactionStatusDesc() {
        return transactionStatusDesc;
    }

    public void setTransactionStatusDesc(String transactionStatusDesc) {
        this.transactionStatusDesc = transactionStatusDesc;
    }

    public OffsetDateTime getPaidTime() {
        return paidTime;
    }

    public void setPaidTime(OffsetDateTime paidTime) {
        this.paidTime = paidTime;
    }

    public Amount getAmount() {
        return amount;
    }

    public void setAmount(Amount amount) {
        this.amount = amount;
    }
}
