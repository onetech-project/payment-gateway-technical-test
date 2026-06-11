package id.co.manjo.paymentgateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * SNAP amount object: {@code {"value": "10000.00", "currency": "IDR"}}.
 * The value is carried as a String over the wire (SNAP convention) and parsed to BigDecimal.
 */
public class Amount {

    @NotNull(message = "amount.value is required")
    @NotBlank(message = "amount.value is required")
    private String value;

    private String currency = "IDR";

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

    /** Parses {@link #value} to BigDecimal, or null if it isn't a valid number. */
    public BigDecimal toBigDecimal() {
        try {
            return new BigDecimal(value);
        } catch (Exception e) {
            return null;
        }
    }
}
