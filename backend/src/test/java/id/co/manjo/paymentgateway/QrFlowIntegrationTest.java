package id.co.manjo.paymentgateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.co.manjo.paymentgateway.security.SignatureService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class QrFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    SignatureService signatureService;

    @Autowired
    ObjectMapper objectMapper;

    @BeforeEach
    void useJdkHttpClient() {
        // The legacy HttpURLConnection throws HttpRetryException on a 401-with-body POST.
        // java.net.http.HttpClient returns the 401 (and its body) cleanly.
        rest.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private HttpHeaders signedHeaders(String relativeUrl, String body) {
        String ts = OffsetDateTime.now().toString();
        String sig = signatureService.sign("POST", relativeUrl, body, ts);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-TIMESTAMP", ts);
        headers.set("X-SIGNATURE", sig);
        return headers;
    }

    private String uniquePartnerRef(String suffix) {
        return "DIRECT-API-NMS-" + suffix + "-" + System.nanoTime();
    }

    @Test
    void generate_happyPath_returns2004700_andPersists() {
        String partnerRef = uniquePartnerRef("happy");
        String body = """
                {"partnerReferenceNo":"%s","merchantId":"EP27842182",
                 "amount":{"value":"10000.00","currency":"IDR"}}""".formatted(partnerRef);

        HttpEntity<String> req = new HttpEntity<>(body, signedHeaders("/api/v1/qr/generate", body));
        ResponseEntity<String> resp = rest.postForEntity(url("/api/v1/qr/generate"), req, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("\"responseCode\":\"2004700\"");
        assertThat(resp.getBody()).contains("\"qrContent\"");

        String referenceNo = readField(resp.getBody(), "referenceNo");
        ResponseEntity<String> lookup =
                rest.getForEntity(url("/api/v1/qr/transactions/" + referenceNo), String.class);
        assertThat(lookup.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(lookup.getBody()).contains("\"status\":\"INITIATED\"");
    }

    @Test
    void generate_invalidSignature_returns401() {
        String body = """
                {"partnerReferenceNo":"%s","merchantId":"EP1",
                 "amount":{"value":"10000.00","currency":"IDR"}}""".formatted(uniquePartnerRef("badsig"));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-TIMESTAMP", OffsetDateTime.now().toString());
        headers.set("X-SIGNATURE", "this-is-not-a-valid-signature");

        ResponseEntity<String> resp = rest.postForEntity(
                url("/api/v1/qr/generate"), new HttpEntity<>(body, headers), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(resp.getBody()).contains("\"responseCode\":\"4010000\"");
    }

    @Test
    void generate_zeroAmount_returns400() {
        String body = """
                {"partnerReferenceNo":"%s","merchantId":"EP1",
                 "amount":{"value":"0","currency":"IDR"}}""".formatted(uniquePartnerRef("zero"));

        HttpEntity<String> req = new HttpEntity<>(body, signedHeaders("/api/v1/qr/generate", body));
        ResponseEntity<String> resp = rest.postForEntity(url("/api/v1/qr/generate"), req, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).contains("greater than 0");
    }

    @Test
    void payment_unknownReference_returns404() {
        String body = """
                {"originalReferenceNo":"A9999999999","transactionStatusDesc":"Success",
                 "paidTime":"2025-09-21T09:25:00+07:00",
                 "amount":{"value":"10000.00","currency":"IDR"}}""";

        HttpEntity<String> req = new HttpEntity<>(body, signedHeaders("/api/v1/qr/payment", body));
        ResponseEntity<String> resp = rest.postForEntity(url("/api/v1/qr/payment"), req, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resp.getBody()).contains("Transaction Not Found");
    }

    @Test
    void payment_success_updatesStatusAndPaidDate() {
        // 1. generate a transaction
        String partnerRef = uniquePartnerRef("pay");
        String genBody = """
                {"partnerReferenceNo":"%s","merchantId":"EP1",
                 "amount":{"value":"10000.00","currency":"IDR"}}""".formatted(partnerRef);
        ResponseEntity<String> gen = rest.postForEntity(url("/api/v1/qr/generate"),
                new HttpEntity<>(genBody, signedHeaders("/api/v1/qr/generate", genBody)), String.class);
        String referenceNo = readField(gen.getBody(), "referenceNo");

        // 2. settle it
        String payBody = """
                {"originalReferenceNo":"%s","originalPartnerReferenceNo":"%s",
                 "transactionStatusDesc":"Success","paidTime":"2025-09-21T09:25:00+07:00",
                 "amount":{"value":"10000.00","currency":"IDR"}}""".formatted(referenceNo, partnerRef);
        ResponseEntity<String> pay = rest.postForEntity(url("/api/v1/qr/payment"),
                new HttpEntity<>(payBody, signedHeaders("/api/v1/qr/payment", payBody)), String.class);

        assertThat(pay.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pay.getBody()).contains("\"responseCode\":\"2005100\"");

        // 3. verify persisted state
        ResponseEntity<String> lookup =
                rest.getForEntity(url("/api/v1/qr/transactions/" + referenceNo), String.class);
        assertThat(lookup.getBody()).contains("\"status\":\"PAID\"");
        assertThat(lookup.getBody()).contains("\"paidDate\":\"2025-09-21");
    }

    @Test
    void search_byStatus_returnsSeededRows() {
        ResponseEntity<String> resp = rest.exchange(
                url("/api/v1/qr/transactions?status=PAID"),
                HttpMethod.GET, HttpEntity.EMPTY, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("A0000000571");
    }

    private String readField(String json, String field) {
        try {
            return objectMapper.readTree(json).get(field).asText();
        } catch (Exception e) {
            throw new RuntimeException("Could not read field " + field + " from " + json, e);
        }
    }
}
