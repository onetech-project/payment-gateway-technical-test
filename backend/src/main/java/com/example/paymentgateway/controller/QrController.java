package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.GenerateQrRequest;
import com.example.paymentgateway.dto.GenerateQrResponse;
import com.example.paymentgateway.dto.PaymentRequest;
import com.example.paymentgateway.dto.PaymentResponse;
import com.example.paymentgateway.service.PaymentService;
import com.example.paymentgateway.service.QrService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/qr")
@Tag(name = "QRIS", description = "Generate QR (1A) and Payment callback (1B)")
public class QrController {

    private final QrService qrService;
    private final PaymentService paymentService;

    public QrController(QrService qrService, PaymentService paymentService) {
        this.qrService = qrService;
        this.paymentService = paymentService;
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate QR MPM (Task 1A)",
            description = "Validates HMAC signature + amount > 0, persists the transaction, "
                    + "and returns a dummy QRIS payload.")
    @Parameters({
            @Parameter(name = "X-TIMESTAMP", in = ParameterIn.HEADER, required = true,
                    description = "ISO-8601 request timestamp, e.g. 2025-07-25T10:15:00+07:00",
                    example = "2025-07-25T10:15:00+07:00"),
            @Parameter(name = "X-SIGNATURE", in = ParameterIn.HEADER, required = true,
                    description = "HMAC-SHA256 over the canonical request "
                            + "(generate one with tools/sign.mjs)")})
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "QR generated — responseCode 2004700"),
            @ApiResponse(responseCode = "400",
                    description = "Validation failure (missing field, malformed or non-positive amount)"),
            @ApiResponse(responseCode = "401",
                    description = "Missing or invalid X-SIGNATURE / X-TIMESTAMP")})
    public ResponseEntity<GenerateQrResponse> generate(@Valid @RequestBody GenerateQrRequest request) {
        return ResponseEntity.ok(qrService.generate(request));
    }

    @PostMapping("/payment")
    @Operation(summary = "QR Payment callback (Task 1B)",
            description = "Validates HMAC signature, looks up the transaction by referenceNo, "
                    + "updates status + paidDate, and fires the outbound notification.")
    @Parameters({
            @Parameter(name = "X-TIMESTAMP", in = ParameterIn.HEADER, required = true,
                    description = "ISO-8601 request timestamp, e.g. 2025-07-25T10:15:00+07:00",
                    example = "2025-07-25T10:15:00+07:00"),
            @Parameter(name = "X-SIGNATURE", in = ParameterIn.HEADER, required = true,
                    description = "HMAC-SHA256 over the canonical request "
                            + "(generate one with tools/sign.mjs)")})
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Payment applied — responseCode 2005100"),
            @ApiResponse(responseCode = "400",
                    description = "Validation failure (missing field, malformed amount)"),
            @ApiResponse(responseCode = "401",
                    description = "Missing or invalid X-SIGNATURE / X-TIMESTAMP"),
            @ApiResponse(responseCode = "404",
                    description = "Unknown originalReferenceNo")})
    public ResponseEntity<PaymentResponse> payment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(paymentService.applyPayment(request));
    }
}
