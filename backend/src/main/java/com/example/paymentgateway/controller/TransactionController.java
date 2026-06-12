package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.PagedTransactions;
import com.example.paymentgateway.dto.TransactionView;
import com.example.paymentgateway.service.TransactionQueryService;
import com.example.paymentgateway.service.TransactionQueryService.TransactionQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Read endpoints powering the Merchant Status Tracker UI.
 */
@RestController
@RequestMapping("/api/v1/qr/transactions")
@Tag(name = "Merchant Status Tracker", description = "Query transactions and status")
public class TransactionController {

    private final TransactionQueryService queryService;

    public TransactionController(TransactionQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping
    @Operation(summary = "Search transactions",
            description = "Filter by any combination of merchantId, trxId, partnerReferenceNo, "
                    + "referenceNo, status, transactionDate, paidDate. Results are paged "
                    + "(default 50, max 100 per page) and sorted by transactionDate desc.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paged result (may be empty)")})
    public PagedTransactions search(
            @RequestParam(required = false) String merchantId,
            @RequestParam(required = false) String trxId,
            @RequestParam(required = false) String partnerReferenceNo,
            @RequestParam(required = false) String referenceNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate transactionDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        return queryService.search(new TransactionQuery(
                merchantId, trxId, partnerReferenceNo, referenceNo, status, transactionDate, paidDate),
                page, size);
    }

    @GetMapping("/{referenceNo}")
    @Operation(summary = "Get a transaction by referenceNo",
            description = "Returns 404 with 'Transaction Not Found' when absent.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transaction found"),
            @ApiResponse(responseCode = "404", description = "Transaction Not Found")})
    public TransactionView getByReferenceNo(@PathVariable String referenceNo) {
        return queryService.getByReferenceNo(referenceNo);
    }
}
