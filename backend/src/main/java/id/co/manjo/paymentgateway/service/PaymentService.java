package id.co.manjo.paymentgateway.service;

import id.co.manjo.paymentgateway.dto.PaymentRequest;
import id.co.manjo.paymentgateway.dto.PaymentResponse;
import id.co.manjo.paymentgateway.entity.Transaction;
import id.co.manjo.paymentgateway.entity.TransactionStatus;
import id.co.manjo.paymentgateway.exception.TransactionNotFoundException;
import id.co.manjo.paymentgateway.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Task 1B — QR Payment callback. Looks up the transaction by referenceNo,
 * updates status + paidDate from the callback, then fires the outbound notification.
 */
@Service
public class PaymentService {

    private final TransactionRepository repository;
    private final NotificationService notificationService;

    public PaymentService(TransactionRepository repository, NotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
    }

    @Transactional
    public PaymentResponse applyPayment(PaymentRequest request) {
        Transaction tx = repository.findByReferenceNumber(request.getOriginalReferenceNo())
                .orElseThrow(() -> new TransactionNotFoundException(request.getOriginalReferenceNo()));

        TransactionStatus newStatus = TransactionStatus.fromDescription(request.getTransactionStatusDesc());
        tx.setStatus(newStatus);
        tx.setPaidDate(newStatus == TransactionStatus.PAID
                ? (request.getPaidTime() != null ? request.getPaidTime() : OffsetDateTime.now())
                : null);
        repository.save(tx);

        // Fire the outbound Payment Notification (3rd API) once settled.
        if (newStatus == TransactionStatus.PAID) {
            notificationService.notifyMerchant(tx);
        }

        return PaymentResponse.success(request.getTransactionStatusDesc());
    }
}
