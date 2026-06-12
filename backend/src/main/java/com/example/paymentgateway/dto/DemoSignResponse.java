package com.example.paymentgateway.dto;

/**
 * Response for the DEMO-ONLY {@code POST /api/v1/qr/demo/sign} endpoint.
 * The caller must send {@code canonicalBody} verbatim as the downstream request body,
 * together with the X-TIMESTAMP and X-SIGNATURE headers, so client/server minification
 * cannot diverge.
 */
public record DemoSignResponse(
        String timestamp,
        String signature,
        String canonicalBody) {
}
