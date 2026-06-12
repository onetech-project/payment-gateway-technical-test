package id.co.manjo.paymentgateway.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.co.manjo.paymentgateway.config.ManjoProperties;
import id.co.manjo.paymentgateway.dto.Amount;
import id.co.manjo.paymentgateway.dto.PaymentNotification;
import id.co.manjo.paymentgateway.entity.Transaction;
import id.co.manjo.paymentgateway.security.SignatureService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import java.net.URI;
import java.time.Duration;
import java.time.OffsetDateTime;

/**
 * Payment Notification (3rd API) — sends a signed outbound callback to the merchant
 * once a payment settles. Best-effort: failures are logged, never bubble up to the
 * payment caller.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final String NOTIFY_PATH = "/api/v1/qr/notify";

    private final WebClient webClient;
    private final ManjoProperties properties;
    private final SignatureService signatureService;
    private final ObjectMapper objectMapper;

    public NotificationService(WebClient webClient,
                               ManjoProperties properties,
                               SignatureService signatureService,
                               ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.properties = properties;
        this.signatureService = signatureService;
        this.objectMapper = objectMapper;
    }

    public void notifyMerchant(Transaction tx) {
        String url = properties.getNotification().getCallbackUrl();
        PaymentNotification payload = new PaymentNotification(
                tx.getReferenceNumber(),
                tx.getPartnerReferenceNumber(),
                tx.getStatus().name(),
                new Amount(tx.getAmountValue().toPlainString(), tx.getCurrency()),
                tx.getPaidDate() == null ? null : tx.getPaidDate().toString());

        try {
            String body = objectMapper.writeValueAsString(payload);
            String timestamp = OffsetDateTime.now().toString();
            String relativeUrl = relativeUrlOf(url);
            String signature = signatureService.sign("POST", relativeUrl, body, timestamp);

            webClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-TIMESTAMP", timestamp)
                    .header("X-SIGNATURE", signature)
                    .bodyValue(body)
                    .retrieve()
                    .toBodilessEntity()
                    // Best-effort delivery with bounded exponential backoff so a brief merchant
                    // outage doesn't silently drop the notification on the very first failure.
                    .retryWhen(Retry.backoff(3, Duration.ofSeconds(2)).maxBackoff(Duration.ofSeconds(20)))
                    .subscribe(
                            ok -> log.info("Payment notification sent for {} -> {}",
                                    tx.getReferenceNumber(), url),
                            err -> log.warn("Payment notification failed for {} after retries: {}",
                                    tx.getReferenceNumber(), err.getMessage()));
        } catch (Exception e) {
            log.warn("Unable to build/send payment notification for {}: {}",
                    tx.getReferenceNumber(), e.getMessage());
        }
    }

    private String relativeUrlOf(String url) {
        try {
            String path = URI.create(url).getPath();
            return (path == null || path.isBlank()) ? NOTIFY_PATH : path;
        } catch (Exception e) {
            return NOTIFY_PATH;
        }
    }
}
