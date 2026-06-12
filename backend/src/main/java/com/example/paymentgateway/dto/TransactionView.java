package com.example.paymentgateway.dto;

import com.example.paymentgateway.entity.Transaction;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Read model returned to the Merchant Status Tracker UI. Flattens the entity into
 * the fields the web table + mobile list display.
 */
public record TransactionView(
        String referenceNo,
        String partnerReferenceNo,
        String merchantId,
        String merchantName,
        String trxId,
        BigDecimal amount,
        String currency,
        String status,
        String mpan,
        String cpan,
        String issuer,
        String custRefNo,
        String rrn,
        OffsetDateTime transactionDate,
        OffsetDateTime expiresAt,
        OffsetDateTime paidDate) {

    public static TransactionView from(Transaction t) {
        return new TransactionView(
                t.getReferenceNumber(),
                t.getPartnerReferenceNumber(),
                t.getMerchantId(),
                t.getMerchantName(),
                t.getTrxId(),
                t.getAmountValue(),
                t.getCurrency(),
                t.getStatus().name(),
                t.getMpan(),
                t.getCpan(),
                t.getIssuer(),
                t.getCustRefNo(),
                t.getRrn(),
                t.getTransactionDate(),
                t.getExpiresAt(),
                t.getPaidDate());
    }
}
