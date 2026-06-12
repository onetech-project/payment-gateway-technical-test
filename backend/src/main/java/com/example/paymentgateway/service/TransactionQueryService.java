package com.example.paymentgateway.service;

import com.example.paymentgateway.dto.PagedTransactions;
import com.example.paymentgateway.dto.TransactionView;
import com.example.paymentgateway.entity.Transaction;
import com.example.paymentgateway.entity.TransactionStatus;
import com.example.paymentgateway.exception.TransactionNotFoundException;
import com.example.paymentgateway.repository.TransactionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Powers the Merchant Status Tracker: filter transactions by any combination of
 * the spec's fields, or fetch a single transaction by referenceNo.
 */
@Service
public class TransactionQueryService {

    private final TransactionRepository repository;

    public TransactionQueryService(TransactionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public TransactionView getByReferenceNo(String referenceNo) {
        return repository.findByReferenceNumber(referenceNo)
                .map(TransactionView::from)
                .orElseThrow(() -> new TransactionNotFoundException(referenceNo));
    }

    /** Hard server-side ceiling on a single page, regardless of what the caller asks for. */
    static final int MAX_PAGE_SIZE = 100;
    static final int DEFAULT_PAGE_SIZE = 50;

    @Transactional(readOnly = true)
    public PagedTransactions search(TransactionQuery query, int page, int size) {
        int safeSize = Math.min(size < 1 ? DEFAULT_PAGE_SIZE : size, MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, safeSize,
                Sort.by(Sort.Direction.DESC, "transactionDate"));
        return PagedTransactions.of(
                repository.findAll(toSpecification(query), pageable).map(TransactionView::from));
    }

    private Specification<Transaction> toSpecification(TransactionQuery q) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (hasText(q.merchantId())) {
                predicates.add(cb.equal(root.get("merchantId"), q.merchantId()));
            }
            if (hasText(q.trxId())) {
                predicates.add(cb.equal(root.get("trxId"), q.trxId()));
            }
            if (hasText(q.partnerReferenceNo())) {
                predicates.add(cb.equal(root.get("partnerReferenceNumber"), q.partnerReferenceNo()));
            }
            if (hasText(q.referenceNo())) {
                predicates.add(cb.equal(root.get("referenceNumber"), q.referenceNo()));
            }
            if (hasText(q.status())) {
                TransactionStatus status = parseStatus(q.status());
                if (status != null) {
                    predicates.add(cb.equal(root.get("status"), status));
                }
            }
            if (q.transactionDate() != null) {
                addDateRange(predicates, cb, root.get("transactionDate"), q.transactionDate());
            }
            if (q.paidDate() != null) {
                addDateRange(predicates, cb, root.get("paidDate"), q.paidDate());
            }

            // Ordering is supplied via Pageable's Sort; keep it out of the spec so the
            // generated count query (used for pagination) stays valid.
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void addDateRange(List<Predicate> predicates,
                              jakarta.persistence.criteria.CriteriaBuilder cb,
                              jakarta.persistence.criteria.Path<OffsetDateTime> path,
                              LocalDate date) {
        OffsetDateTime start = date.atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime end = date.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        predicates.add(cb.greaterThanOrEqualTo(path, start));
        predicates.add(cb.lessThan(path, end));
    }

    private TransactionStatus parseStatus(String raw) {
        try {
            return TransactionStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    /** Immutable filter carrier for {@link #search}. */
    public record TransactionQuery(
            String merchantId,
            String trxId,
            String partnerReferenceNo,
            String referenceNo,
            String status,
            LocalDate transactionDate,
            LocalDate paidDate) {
    }
}
