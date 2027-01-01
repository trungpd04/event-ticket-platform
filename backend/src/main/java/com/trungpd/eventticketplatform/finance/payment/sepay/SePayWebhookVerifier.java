package com.trungpd.eventticketplatform.finance.payment.sepay;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

@Slf4j
@Component
@RequiredArgsConstructor
public class SePayWebhookVerifier {

    private final SePayProperties properties;

    public boolean verify(String rawPayload, String signatureHeader, String timestampHeader) {
        String webhookSecret = properties.getWebhookSecret();

        if (webhookSecret != null && !webhookSecret.isBlank()) {
            return verifyHmac(rawPayload, signatureHeader, timestampHeader, webhookSecret);
        }

        log.warn("SePay webhook verification is not configured");
        return false;
    }

    private boolean verifyHmac(String rawPayload,
                               String signatureHeader,
                               String timestampHeader,
                               String secret) {
        if (signatureHeader == null || timestampHeader == null) {
            return false;
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampHeader);
        } catch (NumberFormatException e) {
            return false;
        }

        // Timestamp is verified as part of the HMAC signature below. The 5-minute window is
        // intentionally not enforced because SePay retries over ~33 minutes; replays are
        // safely ignored by deduplicating external_transaction_id in webhook_inbox.

        String expected = "sha256=" + hmacSha256(timestamp + "." + rawPayload, secret);
        return constantTimeEquals(expected, signatureHeader);
    }

    private String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256", e);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        byte[] aBytes = a.getBytes(StandardCharsets.UTF_8);
        byte[] bBytes = b.getBytes(StandardCharsets.UTF_8);
        return java.security.MessageDigest.isEqual(aBytes, bBytes);
    }
}
