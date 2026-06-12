package id.co.manjo.paymentgateway.service;

import id.co.manjo.paymentgateway.config.ManjoProperties;
import id.co.manjo.paymentgateway.dto.GenerateQrRequest;
import id.co.manjo.paymentgateway.dto.GenerateQrResponse;
import id.co.manjo.paymentgateway.entity.Transaction;
import id.co.manjo.paymentgateway.entity.TransactionStatus;
import id.co.manjo.paymentgateway.exception.DuplicatePartnerReferenceException;
import id.co.manjo.paymentgateway.exception.InvalidAmountException;
import id.co.manjo.paymentgateway.repository.TransactionRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Task 1A — Generate QR MPM. Validates amount, persists the transaction in
 * INITIATED state, and returns a (dummy) QRIS payload.
 */
@Service
public class QrService {

    private final TransactionRepository repository;
    private final ReferenceNumberGenerator referenceGenerator;
    private final ManjoProperties properties;

    public QrService(TransactionRepository repository,
                     ReferenceNumberGenerator referenceGenerator,
                     ManjoProperties properties) {
        this.repository = repository;
        this.referenceGenerator = referenceGenerator;
        this.properties = properties;
    }

    @Transactional
    public GenerateQrResponse generate(GenerateQrRequest request) {
        BigDecimal amount = request.getAmount() == null ? null : request.getAmount().toBigDecimal();
        if (amount == null) {
            throw new InvalidAmountException("amount.value must be a valid number");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException("amount.value must be greater than 0");
        }

        // Fast pre-check for the common case; the unique constraint + catch below
        // closes the TOCTOU window so concurrent duplicates also return a clean 409.
        if (repository.existsByPartnerReferenceNumber(request.getPartnerReferenceNo())) {
            throw new DuplicatePartnerReferenceException(request.getPartnerReferenceNo());
        }

        String referenceNo = referenceGenerator.next();
        String currency = request.getAmount().getCurrency() == null
                ? "IDR" : request.getAmount().getCurrency();
        String qrContent = buildQrContent(request.getMerchantId(), referenceNo, request.getPartnerReferenceNo());

        Transaction tx = new Transaction();
        tx.setId(UUID.randomUUID());
        tx.setMerchantId(request.getMerchantId());
        tx.setTrxId(request.getTrxId());
        tx.setPartnerReferenceNumber(request.getPartnerReferenceNo());
        tx.setReferenceNumber(referenceNo);
        tx.setAmountValue(amount);
        tx.setCurrency(currency);
        tx.setStatus(TransactionStatus.INITIATED);
        tx.setQrContent(qrContent);
        OffsetDateTime now = OffsetDateTime.now();
        tx.setTransactionDate(now);
        tx.setExpiresAt(now.plusMinutes(properties.getQr().getExpiryMinutes()));

        try {
            repository.saveAndFlush(tx);
        } catch (DataIntegrityViolationException e) {
            // Lost a race on the unique partnerReferenceNo constraint.
            throw new DuplicatePartnerReferenceException(request.getPartnerReferenceNo());
        }

        return GenerateQrResponse.success(referenceNo, request.getPartnerReferenceNo(), qrContent);
    }

    /**
     * Produces a dummy EMVCo/QRIS-looking string. Per the spec the actual content
     * is irrelevant ("sembarang qr tidak masalah") — only the shape matters.
     */
    private String buildQrContent(String merchantId, String referenceNo, String partnerReferenceNo) {
        return "00020101021226620015ID.CO.MANJO.WWW0118"
                + merchantId
                + "0303UMI5204481653033605802ID5909MANJOTEST6013JAKARTA"
                + "62" + String.format("%02d", partnerReferenceNo.length()) + partnerReferenceNo
                + "0703" + referenceNo
                + "6304MNJO";
    }
}
