package com.example.paymentgateway.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Bounded, paged result for the Merchant Status Tracker search. Prevents a single
 * unauthenticated call from dumping the entire ledger in one response.
 */
public record PagedTransactions(
        List<TransactionView> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static PagedTransactions of(Page<TransactionView> page) {
        return new PagedTransactions(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
