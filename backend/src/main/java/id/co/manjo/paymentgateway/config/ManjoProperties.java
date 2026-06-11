package id.co.manjo.paymentgateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly-typed binding for the {@code manjo.*} settings in application.yml.
 */
@ConfigurationProperties(prefix = "manjo")
public class ManjoProperties {

    private final Security security = new Security();
    private final Notification notification = new Notification();

    public Security getSecurity() {
        return security;
    }

    public Notification getNotification() {
        return notification;
    }

    public static class Security {
        /** Shared secret for the simulated SNAP HMAC-SHA256 signature. */
        private String clientSecret = "manjo-super-secret-key";
        /** Allowed clock skew (seconds) between X-TIMESTAMP and server time. */
        private long timestampToleranceSeconds = 300;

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
}
