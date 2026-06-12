package id.co.manjo.paymentgateway.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Allows the Expo Web app (and other browser clients) to call the API cross-origin.
 * Without this, the browser blocks requests from the web bundle (e.g. localhost:8081)
 * to the API on localhost:8080. Origins are configurable via {@code manjo.cors.allowed-origins}.
 *
 * <p>Preflight {@code OPTIONS} requests are unaffected by the signature filter, which only
 * intercepts {@code POST} to the two write endpoints.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final ManjoProperties properties;

    public CorsConfig(ManjoProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(properties.getCors().getAllowedOrigins().toArray(new String[0]))
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("Content-Type", "X-TIMESTAMP", "X-SIGNATURE")
                .allowCredentials(false)
                .maxAge(3600);
    }
}
