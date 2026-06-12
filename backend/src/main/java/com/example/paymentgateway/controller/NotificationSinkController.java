package com.example.paymentgateway.controller;

import com.example.paymentgateway.dto.PaymentNotification;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Demo receiver for the outbound Payment Notification, so the callback is observable
 * end-to-end without standing up an external merchant server. Logs each notification.
 */
@RestController
@RequestMapping("/api/v1/qr")
@Tag(name = "Notification Sink", description = "Demo receiver for outbound Payment Notifications")
public class NotificationSinkController {

    private static final Logger log = LoggerFactory.getLogger(NotificationSinkController.class);

    @PostMapping("/notify-sink")
    @Operation(summary = "Receive a Payment Notification (demo sink)")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Notification received — responseCode 2005200")})
    public Map<String, String> receive(@RequestBody PaymentNotification notification) {
        log.info("[NOTIFY-SINK] received notification: referenceNo={}, status={}, amount={} {}",
                notification.originalReferenceNo(),
                notification.transactionStatusDesc(),
                notification.amount() == null ? null : notification.amount().getValue(),
                notification.amount() == null ? null : notification.amount().getCurrency());
        return Map.of("responseCode", "2005200", "responseMessage", "Notification Received");
    }
}
