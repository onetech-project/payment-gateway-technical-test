package com.example.paymentgateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class AppConfig {

    @Bean
    public WebClient webClient(WebClient.Builder builder) {
        return builder.build();
    }

    /**
     * Primary Jackson mapper: used by Spring MVC and for canonical (minified) JSON in
     * signatures. ISO-8601 dates (not epoch timestamps) so the API/UI show readable times.
     */
    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Bean
    public OpenAPI paymentGatewayOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Payment Gateway Test API")
                .description("QRIS SNAP-style payment gateway — Generate, Payment callback, "
                        + "Query/Status, and outbound Payment Notification.")
                .version("v1"));
    }
}
