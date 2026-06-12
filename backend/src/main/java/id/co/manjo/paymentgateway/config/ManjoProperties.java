package id.co.manjo.paymentgateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Strongly-typed binding for the {@code manjo.*} settings in application.yml.
 */
@ConfigurationProperties(prefix = "manjo")
public class ManjoProperties {

    /** The in-repo default secret; using it outside dev/test is rejected at startup. */
    public static final String DEFAULT_CLIENT_SECRET = "manjo-super-secret-key";

    private final Security security = new Security();
    private final Notification notification = new Notification();
    private final Cors cors = new Cors();
    private final Qr qr = new Qr();

    public Security getSecurity() {
        return security;
    }

    public Notification getNotification() {
        return notification;
    }

    public Cors getCors() {
        return cors;
    }

    public Qr getQr() {
        return qr;
    }

    public static class Security {
        /** Shared secret for the simulated SNAP HMAC-SHA256 signature. */
        private String clientSecret = DEFAULT_CLIENT_SECRET;
        /** Allowed clock skew (seconds) between X-TIMESTAMP and server time. */
        private long timestampToleranceSeconds = 60;

        public String getClientSecret() {
            return clientSecret;
        }

        public void setClientSecret(String clientSecret) {
            this.clientSecret = clientSecret;
        }

        public long getTimestampToleranceSeconds() {
            return timestampToleranceSeconds;
        }

        public void setTimestampToleranceSeconds(long timestampToleranceSeconds) {
            this.timestampToleranceSeconds = timestampToleranceSeconds;
        }
    }

    public static class Notification {
        /** Outbound Payment Notification target URL. */
        private String callbackUrl = "http://localhost:8080/api/v1/qr/notify-sink";

        public String getCallbackUrl() {
            return callbackUrl;
        }

        public void setCallbackUrl(String callbackUrl) {
            this.callbackUrl = callbackUrl;
        }
    }

    public static class Qr {
        /** How long a generated QR stays payable before it is treated as EXPIRED. */
        private long expiryMinutes = 30;

        public long getExpiryMinutes() {
            return expiryMinutes;
        }

        public void setExpiryMinutes(long expiryMinutes) {
            this.expiryMinutes = expiryMinutes;
        }
    }

    public static class Cors {
        /**
         * Origins allowed to call the API from a browser. Matched as patterns, so the
         * default "*" works (no credentials are used). Tighten for production.
         */
        private List<String> allowedOrigins = List.of("*");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }
}
