package id.co.manjo.paymentgateway.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import id.co.manjo.paymentgateway.config.ManjoProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Simulated SNAP (Standar Nasional Open API Pembayaran) signature helper.
 *
 * <p>String-to-sign recipe:
 * <pre>
 *   stringToSign = HTTPMethod + ":" + relativeUrl + ":" +
 *                  lowerHex(SHA-256(minify(requestBody))) + ":" + X-TIMESTAMP
 *   signature    = Base64( HMAC-SHA256(stringToSign, clientSecret) )
 * </pre>
 * The body is canonicalised (minified) so whitespace differences don't change the hash.
 */
@Service
public class SignatureService {

    private static final String HMAC_ALG = "HmacSHA256";

    private final ManjoProperties properties;
    private final ObjectMapper objectMapper;

    public SignatureService(ManjoProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /** Builds the canonical string-to-sign for the given request parts. */
    public String buildStringToSign(String method, String relativeUrl, String rawBody, String timestamp) {
        String bodyHash = lowerHexSha256(minify(rawBody));
        return method.toUpperCase() + ":" + relativeUrl + ":" + bodyHash + ":" + timestamp;
    }

    /** Computes the Base64 HMAC-SHA256 signature for the given request parts. */
    public String sign(String method, String relativeUrl, String rawBody, String timestamp) {
        String stringToSign = buildStringToSign(method, relativeUrl, rawBody, timestamp);
        return hmacBase64(stringToSign, properties.getSecurity().getClientSecret());
    }

    /** Constant-time comparison of the provided signature against the expected one. */
    public boolean isValid(String method, String relativeUrl, String rawBody,
                           String timestamp, String providedSignature) {
        if (providedSignature == null || providedSignature.isBlank()) {
            return false;
        }
        String expected = sign(method, relativeUrl, rawBody, timestamp);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.getBytes(StandardCharsets.UTF_8));
    }

    private String minify(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return "";
        }
        try {
            JsonNode node = objectMapper.readTree(rawBody);
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            // Not JSON — sign the raw bytes as-is.
            return rawBody;
        }
    }

    private String lowerHexSha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private String hmacBase64(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALG));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256", e);
        }
    }
}
