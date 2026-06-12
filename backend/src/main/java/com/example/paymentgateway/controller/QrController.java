package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.GenerateQrRequest;
import com.example.paymentgateway.dto.GenerateQrResponse;
import com.example.paymentgateway.dto.PaymentRequest;
import com.example.paymentgateway.dto.PaymentResponse;
import com.example.paymentgateway.service.PaymentService;
import com.example.paymentgateway.service.QrService;
import io.swagger.v3.oas.annotations.Operation;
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
    public ResponseEntity<GenerateQrResponse> generate(@Valid @RequestBody GenerateQrRequest request) {
        return ResponseEntity.ok(qrService.generate(request));
    }

    @PostMapping("/payment")
    @Operation(summary = "QR Payment callback (Task 1B)",
            description = "Validates HMAC signature, looks up the transaction by referenceNo, "
                    + "updates status + paidDate, and fires the outbound notification.")
    public ResponseEntity<PaymentResponse> payment(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(paymentService.applyPayment(request));
    }
}
