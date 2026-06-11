package id.co.manjo.paymentgateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.co.manjo.paymentgateway.config.ManjoProperties;
import id.co.manjo.paymentgateway.security.SignatureService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SignatureServiceTest {

    private SignatureService signatureService;

    @BeforeEach
    void setUp() {
        ManjoProperties props = new ManjoProperties();
        props.getSecurity().setClientSecret("unit-test-secret");
        signatureService = new SignatureService(props, new ObjectMapper());
    }

    @Test
    void signatureRoundTrip_isValid() {
        String method = "POST";
        String url = "/api/v1/qr/generate";
        String body = "{\"merchantId\":\"EP1\",\"amount\":{\"value\":\"10000.00\",\"currency\":\"IDR\"}}";
        String ts = "2025-09-21T09:25:00+07:00";

        String signature = signatureService.sign(method, url, body, ts);

        assertThat(signatureService.isValid(method, url, body, ts, signature)).isTrue();
    }

    @Test
    void minifiedAndPrettyBody_produceSameSignature() {
        String method = "POST";
        String url = "/api/v1/qr/generate";
        String pretty = "{\n  \"merchantId\": \"EP1\",\n  \"amount\": {\"value\": \"10000.00\"}\n}";
        String minified = "{\"merchantId\":\"EP1\",\"amount\":{\"value\":\"10000.00\"}}";
        String ts = "2025-09-21T09:25:00+07:00";

        assertThat(signatureService.sign(method, url, pretty, ts))
                .isEqualTo(signatureService.sign(method, url, minified, ts));
    }

    @Test
    void tamperedBody_isRejected() {
        String method = "POST";
        String url = "/api/v1/qr/generate";
        String body = "{\"amount\":{\"value\":\"10000.00\"}}";
        String ts = "2025-09-21T09:25:00+07:00";
        String signature = signatureService.sign(method, url, body, ts);

        String tampered = "{\"amount\":{\"value\":\"99999.00\"}}";
        assertThat(signatureService.isValid(method, url, tampered, ts, signature)).isFalse();
    }

    @Test
    void nullSignature_isRejected() {
        assertThat(signatureService.isValid("POST", "/x", "{}", "2025-01-01T00:00:00+07:00", null))
                .isFalse();
    }
}
