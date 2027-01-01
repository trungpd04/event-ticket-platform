package com.trungpd.eventticketplatform.finance.payment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trungpd.eventticketplatform.finance.payment.PaymentProviderFactory;
import com.trungpd.eventticketplatform.finance.payment.PaymentProviderType;
import com.trungpd.eventticketplatform.finance.payment.webhook.WebhookInboxService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Ingestion endpoint for SePay webhooks.
 * <p>
 * Follows the "acknowledge fast, process asynchronously" pattern: verifies HMAC signature,
 * persists the raw payload into {@code webhook_inbox} and immediately returns 200 with {"success": true}.
 * Actual payment confirmation and ticket issuance are handled by the independent {@code process} service.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Tag(name = "Payment Webhooks")
public class SePayWebhookController {

    private final PaymentProviderFactory providerFactory;
    private final WebhookInboxService webhookInboxService;
    private final ObjectMapper objectMapper;

    private static final String SEPAY_SIGNATURE_HEADER = "X-SePay-Signature";
    private static final String SEPAY_TIMESTAMP_HEADER = "X-SePay-Timestamp";

    @PostMapping(value = "/sepay", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Boolean>> handleSePayWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = SEPAY_SIGNATURE_HEADER, required = false) String signature,
            @RequestHeader(value = SEPAY_TIMESTAMP_HEADER, required = false) String timestamp) {

        // 1. Reject unauthenticated payloads before touching the database (401 so caller knows auth failed).
        var provider = providerFactory.getProvider(PaymentProviderType.SEPAY);
        if (!provider.verifyWebhook(rawPayload, signature, timestamp)) {
            log.warn("SePay webhook verification failed");
            return ResponseEntity.status(401).body(Map.of("success", false));
        }

        // 2. Extract SePay transaction id for deduplication. Malformed JSON / missing id is a permanent
        //    error (400) so SePay does not waste retries on a payload we can never parse.
        String transactionId;
        try {
            var root = objectMapper.readTree(rawPayload);
            var idNode = root != null ? root.get("id") : null;
            if (idNode == null || idNode.isNull()) {
                log.warn("SePay webhook missing transaction id");
                return ResponseEntity.badRequest().body(Map.of("success", false));
            }
            transactionId = idNode.asText();
        } catch (Exception e) {
            log.warn("SePay webhook invalid JSON payload", e);
            return ResponseEntity.badRequest().body(Map.of("success", false));
        }

        // 3. Persist into inbox (idempotent ON CONFLICT DO NOTHING). Duplicate deliveries also get 200
        //    because they have already been accepted. Any DB failure here bubbles up as HTTP 500.
        boolean inserted = webhookInboxService.ingest(transactionId, rawPayload);
        if (!inserted) {
            log.info("SePay webhook transaction {} already queued or processed", transactionId);
        }
        return ResponseEntity.ok(Map.of("success", true));
    }
}
