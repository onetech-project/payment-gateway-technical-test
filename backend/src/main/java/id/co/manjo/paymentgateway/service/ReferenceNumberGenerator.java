package id.co.manjo.paymentgateway.service;

import id.co.manjo.paymentgateway.repository.TransactionRepository;
import org.springframework.stereotype.Component;

/**
 * Mints transaction reference numbers in the form {@code A0000000577}:
 * the letter 'A' followed by a zero-padded, DB-backed monotonic sequence.
 */
@Component
public class ReferenceNumberGenerator {

    private static final String PREFIX = "A";
    private static final int WIDTH = 10;

    private final TransactionRepository repository;

    public ReferenceNumberGenerator(TransactionRepository repository) {
        this.repository = repository;
    }

    public String next() {
        long seq = repository.nextReferenceSequence();
        return PREFIX + String.format("%0" + WIDTH + "d", seq);
    }
}
