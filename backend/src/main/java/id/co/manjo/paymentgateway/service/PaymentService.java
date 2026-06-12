package id.co.manjo.paymentgateway.service;

import id.co.manjo.paymentgateway.dto.PaymentRequest;
import id.co.manjo.paymentgateway.dto.PaymentResponse;
import id.co.manjo.paymentgateway.entity.Transaction;
import id.co.manjo.paymentgateway.entity.TransactionStatus;
import id.co.manjo.paymentgateway.exception.AmountMismatchException;
import id.co.manjo.paymentgateway.exception.ExpiredTransactionException;
import id.co.manjo.paymentgateway.exception.InvalidTransactionStateException;
import id.co.manjo.paymentgateway.exception.TransactionNotFoundException;
import id.co.manjo.paymentgateway.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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

    // noRollbackFor: expiring a transaction is itself a state change we must persist; the
    // ExpiredTransactionException only signals the 409 to the caller, it should not undo the
    // INITIATED -> EXPIRED transition committed just before it is thrown.
    @Transactional(noRollbackFor = ExpiredTransactionException.class)
    public PaymentResponse applyPayment(PaymentRequest request) {
        Transaction tx = repository.findByReferenceNumber(request.getOriginalReferenceNo())
                .orElseThrow(() -> new TransactionNotFoundException(request.getOriginalReferenceNo()));

        verifyAmount(tx, request);

        TransactionStatus newStatus = TransactionStatus.fromDescription(request.getTransactionStatusDesc());
        TransactionStatus current = tx.getStatus();

        // A transaction can only be settled once. Reject or no-op any callback that
        // arrives after the transaction has already left the INITIATED state.
        if (current != TransactionStatus.INITIATED) {
            if (current == newStatus) {
                // Idempotent replay of the same outcome: acknowledge without mutating
                // state or re-firing the notification.
                return PaymentResponse.success(request.getTransactionStatusDesc());
            }
            throw new InvalidTransactionStateException(current, newStatus);
        }

        // The QR's payment window has lapsed: lock it into EXPIRED and refuse to settle.
        // An explicit "Expired" callback is the one outcome we accept here (idempotently).
        if (isExpired(tx)) {
            tx.setStatus(TransactionStatus.EXPIRED);
            repository.save(tx);
            if (newStatus == TransactionStatus.EXPIRED) {
                return PaymentResponse.success(request.getTransactionStatusDesc());
            }
            throw new ExpiredTransactionException(tx.getReferenceNumber());
        }

        tx.setStatus(newStatus);
        if (newStatus == TransactionStatus.PAID) {
            tx.setPaidDate(request.getPaidTime() != null ? request.getPaidTime() : OffsetDateTime.now());
        }
        repository.save(tx);

        // Fire the outbound Payment Notification (3rd API) once — only on first settlement.
        if (newStatus == TransactionStatus.PAID) {
            notificationService.notifyMerchant(tx);
        }

        return PaymentResponse.success(request.getTransactionStatusDesc());
    }

    /** A transaction is expired once its payment window (expiresAt) has passed. */
    private boolean isExpired(Transaction tx) {
        return tx.getExpiresAt() != null && OffsetDateTime.now().isAfter(tx.getExpiresAt());
    }

    /** Rejects a callback whose amount disagrees with the stored transaction amount. */
    private void verifyAmount(Transaction tx, PaymentRequest request) {
        if (request.getAmount() == null) {
            return; // amount is optional on the callback
        }
        BigDecimal callbackAmount = request.getAmount().toBigDecimal();
        if (callbackAmount == null) {
            throw new AmountMismatchException("amount.value is not a valid number");
        }
        if (tx.getAmountValue().compareTo(callbackAmount) != 0) {
            throw new AmountMismatchException(
                    "Callback amount does not match the transaction amount");
        }
    }
}
