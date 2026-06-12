package com.example.paymentgateway.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * SNAP amount object: {@code {"value": "10000.00", "currency": "IDR"}}.
 * The value is carried as a String over the wire (SNAP convention) and parsed to BigDecimal.
 */
public class Amount {

    @Schema(description = "Positive decimal carried as a string (SNAP convention), max 2 fraction digits",
            example = "150000.00")
    @NotNull(message = "amount.value is required")
    @NotBlank(message = "amount.value is required")
    private String value;

    @Schema(description = "ISO-4217 currency code", example = "IDR")
    private String currency = "IDR";

    /** Plain positive decimal, max 2 fraction digits, up to 16 integer digits (NUMERIC(18,2)). */
    private static final Pattern MONEY = Pattern.compile("\\d{1,16}(\\.\\d{1,2})?");

    public Amount() {
    }

    public Amount(String value, String currency) {
        this.value = value;
        this.currency = currency;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    /**
     * Parses {@link #value} to BigDecimal, or null if it isn't a well-formed money amount.
     * Rejects whitespace-only, scientific notation ("1E3"), negatives, more than 2 decimals,
     * and values that would overflow NUMERIC(18,2) — so callers return a clean 400 rather than
     * letting a DataIntegrityViolation surface as a 500.
     */
    public BigDecimal toBigDecimal() {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (!MONEY.matcher(trimmed).matches()) {
            return null;
        }
        try {
            return new BigDecimal(trimmed);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
