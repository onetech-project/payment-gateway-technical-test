package id.co.manjo.paymentgateway.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps domain + validation errors to SNAP-style {responseCode, responseMessage} bodies.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidAmountException.class)
    public ResponseEntity<Map<String, String>> handleInvalidAmount(InvalidAmountException ex) {
        return body(HttpStatus.BAD_REQUEST, "4004701", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getDefaultMessage())
                .orElse("Invalid request");
        return body(HttpStatus.BAD_REQUEST, "4000000", message);
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(TransactionNotFoundException ex) {
        return body(HttpStatus.NOT_FOUND, "4045100", "Transaction Not Found");
    }

    @ExceptionHandler(DuplicatePartnerReferenceException.class)
    public ResponseEntity<Map<String, String>> handleDuplicate(DuplicatePartnerReferenceException ex) {
        return body(HttpStatus.CONFLICT, "4094700", "Conflict. Duplicate partnerReferenceNo");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "5000000", "Internal Server Error");
    }

    private ResponseEntity<Map<String, String>> body(HttpStatus status, String code, String message) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("responseCode", code);
        map.put("responseMessage", message);
        return ResponseEntity.status(status).body(map);
    }
}
