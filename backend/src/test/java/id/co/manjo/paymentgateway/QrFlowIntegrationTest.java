package id.co.manjo.paymentgateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.co.manjo.paymentgateway.entity.Transaction;
import id.co.manjo.paymentgateway.entity.TransactionStatus;
import id.co.manjo.paymentgateway.repository.TransactionRepository;
import id.co.manjo.paymentgateway.security.SignatureService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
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

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Autowired
    TransactionRepository transactionRepository;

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

    @Test
    void payment_replaySameStatus_isIdempotent() {
        String partnerRef = uniquePartnerRef("replay");
        String referenceNo = generateTransaction(partnerRef, "10000.00");
        settle(referenceNo, partnerRef, "Success", "10000.00");

        // Second identical callback must not change paidDate or re-process.
        ResponseEntity<String> replay = settle(referenceNo, partnerRef, "Success", "10000.00");
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<String> lookup =
                rest.getForEntity(url("/api/v1/qr/transactions/" + referenceNo), String.class);
        assertThat(lookup.getBody()).contains("\"status\":\"PAID\"");
        assertThat(lookup.getBody()).contains("\"paidDate\":\"2025-09-21");
    }

    @Test
    void payment_failedAfterPaid_returns409_andKeepsPaidState() {
        String partnerRef = uniquePartnerRef("conflict");
        String referenceNo = generateTransaction(partnerRef, "10000.00");
        settle(referenceNo, partnerRef, "Success", "10000.00");

        ResponseEntity<String> failed = settle(referenceNo, partnerRef, "Failed", "10000.00");
        assertThat(failed.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // The transaction must remain PAID with its paidDate intact.
        ResponseEntity<String> lookup =
                rest.getForEntity(url("/api/v1/qr/transactions/" + referenceNo), String.class);
        assertThat(lookup.getBody()).contains("\"status\":\"PAID\"");
        assertThat(lookup.getBody()).contains("\"paidDate\":\"2025-09-21");
    }

    @Test
    void payment_amountMismatch_returns400() {
        String partnerRef = uniquePartnerRef("mismatch");
        String referenceNo = generateTransaction(partnerRef, "10000.00");

        ResponseEntity<String> resp = settle(referenceNo, partnerRef, "Success", "99999.00");
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).contains("does not match");
    }

    @Test
    void generate_duplicatePartnerReference_returns409() {
        String partnerRef = uniquePartnerRef("dup");
        generateTransaction(partnerRef, "10000.00");

        String body = """
                {"partnerReferenceNo":"%s","merchantId":"EP1",
                 "amount":{"value":"10000.00","currency":"IDR"}}""".formatted(partnerRef);
        ResponseEntity<String> dup = rest.postForEntity(url("/api/v1/qr/generate"),
                new HttpEntity<>(body, signedHeaders("/api/v1/qr/generate", body)), String.class);

        assertThat(dup.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(dup.getBody()).contains("Duplicate");
    }

    @Test
    void generate_malformedJson_returns400() {
        String body = "{ this is not valid json ";
        ResponseEntity<String> resp = rest.postForEntity(url("/api/v1/qr/generate"),
                new HttpEntity<>(body, signedHeaders("/api/v1/qr/generate", body)), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void search_invalidDateParam_returns400() {
        ResponseEntity<String> resp = rest.exchange(
                url("/api/v1/qr/transactions?transactionDate=not-a-date"),
                HttpMethod.GET, HttpEntity.EMPTY, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void cors_requestWithOrigin_isAllowed() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Origin", "http://localhost:8081");
        ResponseEntity<String> resp = rest.exchange(
                url("/api/v1/qr/transactions"), HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getHeaders().getAccessControlAllowOrigin()).isEqualTo("http://localhost:8081");
    }

    @Test
    void payment_onExpiredTransaction_returns409_andMarksExpired() {
        String referenceNo = persistExpiredInitiated(uniquePartnerRef("expired"));

        ResponseEntity<String> resp = settle(referenceNo, "irrelevant", "Success", "10000.00");
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resp.getBody()).contains("expired");

        // The transaction is now locked into EXPIRED and cannot be paid later.
        ResponseEntity<String> lookup =
                rest.getForEntity(url("/api/v1/qr/transactions/" + referenceNo), String.class);
        assertThat(lookup.getBody()).contains("\"status\":\"EXPIRED\"");
    }

    @Test
    void search_oversizePageSize_isCappedAt100() {
        ResponseEntity<String> resp = rest.exchange(
                url("/api/v1/qr/transactions?size=500"),
                HttpMethod.GET, HttpEntity.EMPTY, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("\"size\":100");
        assertThat(resp.getBody()).contains("\"content\":[");
    }

    @Test
    void generate_oversizePartnerReference_returns400() {
        String partnerRef = "X".repeat(200);
        String body = """
                {"partnerReferenceNo":"%s","merchantId":"EP1",
                 "amount":{"value":"10000.00","currency":"IDR"}}""".formatted(partnerRef);

        HttpEntity<String> req = new HttpEntity<>(body, signedHeaders("/api/v1/qr/generate", body));
        ResponseEntity<String> resp = rest.postForEntity(url("/api/v1/qr/generate"), req, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).contains("at most 128");
    }

    @Test
    void generate_replayedSignature_returns401() {
        String partnerRef = uniquePartnerRef("nonce");
        String body = """
                {"partnerReferenceNo":"%s","merchantId":"EP1",
                 "amount":{"value":"10000.00","currency":"IDR"}}""".formatted(partnerRef);
        // Sign ONCE, then send the identical signed request twice.
        HttpHeaders headers = signedHeaders("/api/v1/qr/generate", body);

        ResponseEntity<String> first = rest.postForEntity(
                url("/api/v1/qr/generate"), new HttpEntity<>(body, headers), String.class);
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<String> replay = rest.postForEntity(
                url("/api/v1/qr/generate"), new HttpEntity<>(body, headers), String.class);
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(replay.getBody()).contains("replay");
    }

    @Test
    void concurrentSettlement_secondStaleWrite_failsOptimisticLock() {
        // Persist an INITIATED tx, then load two independent (detached) copies — both at
        // version 0 — to mimic two payment callbacks that read before either has written.
        String referenceNo = persistFreshInitiated(uniquePartnerRef("optlock"));
        Transaction first = transactionRepository.findByReferenceNumber(referenceNo).orElseThrow();
        Transaction second = transactionRepository.findByReferenceNumber(referenceNo).orElseThrow();

        first.setStatus(TransactionStatus.PAID);
        transactionRepository.saveAndFlush(first); // wins: version 0 -> 1

        second.setStatus(TransactionStatus.FAILED);
        assertThatThrownBy(() -> transactionRepository.saveAndFlush(second))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    /** Inserts a fresh INITIATED transaction with a future expiry and returns its referenceNo. */
    private String persistFreshInitiated(String partnerRef) {
        String referenceNo = "A" + System.nanoTime();
        Transaction tx = newInitiated(partnerRef, referenceNo);
        tx.setExpiresAt(OffsetDateTime.now().plusHours(1));
        transactionRepository.saveAndFlush(tx);
        return referenceNo;
    }

    /** Inserts an already-expired INITIATED transaction directly and returns its referenceNo. */
    private String persistExpiredInitiated(String partnerRef) {
        String referenceNo = "A" + System.nanoTime();
        Transaction tx = newInitiated(partnerRef, referenceNo);
        tx.setTransactionDate(OffsetDateTime.now().minusHours(2));
        tx.setExpiresAt(OffsetDateTime.now().minusHours(1)); // expired an hour ago
        transactionRepository.saveAndFlush(tx);
        return referenceNo;
    }

    /** Builds (but does not persist) a minimal INITIATED transaction with required fields set. */
    private Transaction newInitiated(String partnerRef, String referenceNo) {
        Transaction tx = new Transaction();
        tx.setId(UUID.randomUUID());
        tx.setMerchantId("EP1");
        tx.setPartnerReferenceNumber(partnerRef);
        tx.setReferenceNumber(referenceNo);
        tx.setAmountValue(new BigDecimal("10000.00"));
        tx.setCurrency("IDR");
        tx.setStatus(TransactionStatus.INITIATED);
        tx.setTransactionDate(OffsetDateTime.now());
        return tx;
    }

    /** Generates a transaction and returns its referenceNo. */
    private String generateTransaction(String partnerRef, String amountValue) {
        String body = """
                {"partnerReferenceNo":"%s","merchantId":"EP1",
                 "amount":{"value":"%s","currency":"IDR"}}""".formatted(partnerRef, amountValue);
        ResponseEntity<String> resp = rest.postForEntity(url("/api/v1/qr/generate"),
                new HttpEntity<>(body, signedHeaders("/api/v1/qr/generate", body)), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        return readField(resp.getBody(), "referenceNo");
    }

    /** Sends a payment callback for the given reference and returns the raw response. */
    private ResponseEntity<String> settle(String referenceNo, String partnerRef, String statusDesc, String amountValue) {
        String body = """
                {"originalReferenceNo":"%s","originalPartnerReferenceNo":"%s",
                 "transactionStatusDesc":"%s","paidTime":"2025-09-21T09:25:00+07:00",
                 "amount":{"value":"%s","currency":"IDR"}}"""
                .formatted(referenceNo, partnerRef, statusDesc, amountValue);
        return rest.postForEntity(url("/api/v1/qr/payment"),
                new HttpEntity<>(body, signedHeaders("/api/v1/qr/payment", body)), String.class);
    }

    private String readField(String json, String field) {
        try {
            return objectMapper.readTree(json).get(field).asText();
        } catch (Exception e) {
            throw new RuntimeException("Could not read field " + field + " from " + json, e);
        }
    }
}
