package id.co.manjo.paymentgateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.co.manjo.paymentgateway.config.ManjoProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enforces the simulated SNAP HMAC-SHA256 signature on the two write endpoints
 * (Generate QR and Payment callback). Invalid or missing signatures are rejected
 * with HTTP 401 and a SNAP-style response body, and the request is NOT processed.
 */
@Component
@Order(1)
public class SignatureFilter extends OncePerRequestFilter {

    static final String HEADER_SIGNATURE = "X-SIGNATURE";
    static final String HEADER_TIMESTAMP = "X-TIMESTAMP";

    private static final Set<String> PROTECTED_PATHS = Set.of(
            "/api/v1/qr/generate",
            "/api/v1/qr/payment");

    /** Reject request bodies larger than this; the signed JSON payloads are tiny. */
    private static final int MAX_BODY_BYTES = 64 * 1024;

    /** Seen signature -> epoch-second when it may be evicted (timestamp + tolerance). */
    private final ConcurrentHashMap<String, Long> seenSignatures = new ConcurrentHashMap<>();

    private final SignatureService signatureService;
    private final ManjoProperties properties;
    private final ObjectMapper objectMapper;

    public SignatureFilter(SignatureService signatureService,
                           ManjoProperties properties,
                           ObjectMapper objectMapper) {
        this.signatureService = signatureService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equalsIgnoreCase(request.getMethod())
                && PROTECTED_PATHS.contains(request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        byte[] body = StreamUtils.copyToByteArray(request.getInputStream());
        if (body.length > MAX_BODY_BYTES) {
            reject(response, "Request body too large");
            return;
        }
        CachedBodyHttpServletRequest cachedRequest = new CachedBodyHttpServletRequest(request, body);

        String timestamp = request.getHeader(HEADER_TIMESTAMP);
        String signature = request.getHeader(HEADER_SIGNATURE);
        String relativeUrl = request.getRequestURI();

        if (timestamp == null || timestamp.isBlank()) {
            reject(response, "Missing X-TIMESTAMP header");
            return;
        }
        if (!timestampWithinTolerance(timestamp)) {
            reject(response, "Stale or invalid X-TIMESTAMP");
            return;
        }
        if (!signatureService.isValid(request.getMethod(), relativeUrl,
                cachedRequest.getBodyAsString(), timestamp, signature)) {
            reject(response, "Unauthorized. Invalid Signature");
            return;
        }
        // Replay guard: a valid signature already binds method+url+body+timestamp, so it is a
        // unique-per-request token. Refuse to process the same one twice within the freshness window.
        if (isReplay(signature)) {
            reject(response, "Duplicate request (replay detected)");
            return;
        }

        filterChain.doFilter(cachedRequest, response);
    }

    /**
     * Records the signature and reports whether it has already been seen. Entries live for the
     * timestamp-tolerance window — beyond that the stale-timestamp check rejects replays anyway.
     */
    private boolean isReplay(String signature) {
        long nowEpoch = OffsetDateTime.now().toEpochSecond();
        long evictAt = nowEpoch + properties.getSecurity().getTimestampToleranceSeconds();
        seenSignatures.values().removeIf(expiry -> expiry < nowEpoch);
        return seenSignatures.putIfAbsent(signature, evictAt) != null;
    }

    private boolean timestampWithinTolerance(String timestamp) {
        try {
            OffsetDateTime ts = OffsetDateTime.parse(timestamp);
            long skew = Math.abs(Duration.between(ts, OffsetDateTime.now()).getSeconds());
            return skew <= properties.getSecurity().getTimestampToleranceSeconds();
        } catch (Exception e) {
            return false;
        }
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        Map<String, String> body = Map.of(
                "responseCode", "4010000",
                "responseMessage", message);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
