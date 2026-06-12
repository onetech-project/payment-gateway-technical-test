package com.example.paymentgateway.dto;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for the DEMO-ONLY {@code POST /api/v1/qr/demo/sign} endpoint.
 * {@code body} is the arbitrary JSON payload the caller intends to send to the signed endpoint.
 */
public class DemoSignRequest {

    @Schema(description = "HTTP method of the downstream signed request", example = "POST")
    @NotBlank(message = "method is required")
    private String method;

    @Schema(description = "Relative URL of the downstream signed request",
            example = "/api/v1/qr/generate")
    @NotBlank(message = "relativeUrl is required")
    private String relativeUrl;

    @Schema(description = "The JSON payload to sign and later send verbatim")
    @NotNull(message = "body is required")
    private JsonNode body;

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getRelativeUrl() {
        return relativeUrl;
    }

    public void setRelativeUrl(String relativeUrl) {
        this.relativeUrl = relativeUrl;
    }

    public JsonNode getBody() {
        return body;
    }

    public void setBody(JsonNode body) {
        this.body = body;
    }
}
