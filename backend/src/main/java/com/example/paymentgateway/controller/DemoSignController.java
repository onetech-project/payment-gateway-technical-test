package com.example.paymentgateway.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.paymentgateway.dto.DemoSignRequest;
import com.example.paymentgateway.dto.DemoSignResponse;
import com.example.paymentgateway.security.SignatureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

/**
 * DEMO ONLY. Signs an arbitrary request so the Expo UI can exercise the signed write
 * endpoints without holding the client secret or pasting signatures by hand.
 *
 * <p><strong>Never enable this in a real deployment</strong> — it will sign anything,
 * which defeats signature authentication. It is gated by
 * {@code app.security.demo-sign-enabled} (default true for dev/test) and the
 * {@code SecretStartupValidator} additionally refuses to boot a prod-like profile on the
 * in-repo default secret.
 */
@RestController
@RequestMapping("/api/v1/qr")
@ConditionalOnProperty(name = "app.security.demo-sign-enabled", havingValue = "true",
        matchIfMissing = true)
@Tag(name = "Demo Signing", description = "DEMO ONLY — sign a request for the UI")
public class DemoSignController {

    private final SignatureService signatureService;
    private final ObjectMapper objectMapper;

    public DemoSignController(SignatureService signatureService, ObjectMapper objectMapper) {
        this.signatureService = signatureService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/demo/sign")
    @Operation(summary = "Sign a demo request (DEMO ONLY)",
            description = "Returns a fresh timestamp + signature and the canonical body the "
                    + "caller must send verbatim to the signed endpoint.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Signed"),
            @ApiResponse(responseCode = "400", description = "Missing method/relativeUrl/body")})
    public DemoSignResponse sign(@Valid @RequestBody DemoSignRequest request) throws JsonProcessingException {
        String canonicalBody = objectMapper.writeValueAsString(request.getBody());
        String timestamp = OffsetDateTime.now().toString();
        String signature = signatureService.sign(
                request.getMethod(), request.getRelativeUrl(), canonicalBody, timestamp);
        return new DemoSignResponse(timestamp, signature, canonicalBody);
    }
}
