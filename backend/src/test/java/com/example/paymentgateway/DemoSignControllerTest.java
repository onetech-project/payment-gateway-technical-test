package com.example.paymentgateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.paymentgateway.security.SignatureService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class DemoSignControllerTest {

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
        rest.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    void demoSign_returnsSignatureThatValidates() throws Exception {
        String partnerRef = "DEMO-SIGN-" + System.nanoTime();
        String signReq = """
                {"method":"POST","relativeUrl":"/api/v1/qr/generate",
                 "body":{"partnerReferenceNo":"%s","merchantId":"EP27842182",
                         "amount":{"value":"10000.00","currency":"IDR"}}}""".formatted(partnerRef);

        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> signResp = rest.postForEntity(
                url("/api/v1/qr/demo/sign"), new HttpEntity<>(signReq, json), String.class);

        assertThat(signResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode signed = objectMapper.readTree(signResp.getBody());
        String timestamp = signed.get("timestamp").asText();
        String signature = signed.get("signature").asText();
        String canonicalBody = signed.get("canonicalBody").asText();

        assertThat(signatureService.isValid(
                "POST", "/api/v1/qr/generate", canonicalBody, timestamp, signature)).isTrue();

        HttpHeaders signedHeaders = new HttpHeaders();
        signedHeaders.setContentType(MediaType.APPLICATION_JSON);
        signedHeaders.set("X-TIMESTAMP", timestamp);
        signedHeaders.set("X-SIGNATURE", signature);
        ResponseEntity<String> genResp = rest.postForEntity(
                url("/api/v1/qr/generate"),
                new HttpEntity<>(canonicalBody, signedHeaders), String.class);

        assertThat(genResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(genResp.getBody()).contains("\"responseCode\":\"2004700\"");
    }
}
