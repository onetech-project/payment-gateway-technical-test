package id.co.manjo.paymentgateway.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;

/**
 * Request body for {@code POST /api/v1/qr/payment} (Task 1B) — the payment callback.
 */
public class PaymentRequest {

    @NotBlank(message = "originalReferenceNo is required")
    private String originalReferenceNo;

    private String originalPartnerReferenceNo;

    @NotBlank(message = "transactionStatusDesc is required")
    private String transactionStatusDesc;

    /** ISO-8601 with offset, e.g. 2025-09-21T09:25:00+07:00. */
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
