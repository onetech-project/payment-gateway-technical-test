package com.example.paymentgateway.dto;

/**
 * Outbound Payment Notification payload (the 3rd API named in the spec).
 * Sent to the merchant's callback URL once a payment settles.
 */
public record PaymentNotification(
        String originalReferenceNo,
        String originalPartnerReferenceNo,
        String transactionStatusDesc,
        Amount amount,
        String paidTime) {
}
