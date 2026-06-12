package id.co.manjo.paymentgateway.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps domain + validation errors to SNAP-style {responseCode, responseMessage} bodies.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidAmountException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAmount(InvalidAmountException ex) {
        return body(HttpStatus.BAD_REQUEST, "4004701", ex.getMessage());
    }

    @ExceptionHandler(AmountMismatchException.class)
    public ResponseEntity<Map<String, String>> handleAmountMismatch(AmountMismatchException ex) {
        return body(HttpStatus.BAD_REQUEST, "4005101", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Invalid request");
        return body(HttpStatus.BAD_REQUEST, "4000000", message);
    }

    /** Malformed / unreadable JSON request body. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException ex) {
        return body(HttpStatus.BAD_REQUEST, "4000001", "Malformed request body");
    }

    /** Wrong type for a query/path parameter (e.g. an unparseable date). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return body(HttpStatus.BAD_REQUEST, "4000002", "Invalid value for parameter '" + ex.getName() + "'");
    }

    /** Missing required query parameter. */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> handleMissingParam(MissingServletRequestParameterException ex) {
        return body(HttpStatus.BAD_REQUEST, "4000003", "Missing required parameter '" + ex.getParameterName() + "'");
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(TransactionNotFoundException ex) {
        return body(HttpStatus.NOT_FOUND, "4045100", "Transaction Not Found");
    }

    @ExceptionHandler(DuplicatePartnerReferenceException.class)
    public ResponseEntity<Map<String, String>> handleDuplicate(DuplicatePartnerReferenceException ex) {
        return body(HttpStatus.CONFLICT, "4094700", "Conflict. Duplicate partnerReferenceNo");
    }

    @ExceptionHandler(InvalidTransactionStateException.class)
    public ResponseEntity<Map<String, String>> handleInvalidState(InvalidTransactionStateException ex) {
        return body(HttpStatus.CONFLICT, "4095101", ex.getMessage());
    }

    @ExceptionHandler(ExpiredTransactionException.class)
    public ResponseEntity<Map<String, String>> handleExpired(ExpiredTransactionException ex) {
        return body(HttpStatus.CONFLICT, "4095102", "Transaction has expired");
    }

    /** Two concurrent payment callbacks raced to settle the same transaction; one loses. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, String>> handleOptimisticLock(OptimisticLockingFailureException ex) {
        return body(HttpStatus.CONFLICT, "4090001", "Concurrent update, please retry");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        // Log type + message at ERROR; keep the full stack trace at DEBUG to limit
        // what lands in centralised logs while still being debuggable on demand.
        log.error("Unhandled exception: {} - {}", ex.getClass().getSimpleName(), ex.getMessage());
        log.debug("Unhandled exception stack trace", ex);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "5000000", "Internal Server Error");
    }

    private ResponseEntity<Map<String, String>> body(HttpStatus status, String code, String message) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("responseCode", code);
        map.put("responseMessage", message);
        return ResponseEntity.status(status).body(map);
    }
}
