package com.trungpd.eventticketprocess.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.trungpd.eventticketprocess.support.WebhookConfigReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Pull-based reconciliation safety net: queries SePay API for recent incoming transfers and
 * enqueues any not-yet-seen transactions into webhook_inbox using a deterministic external id
 * ("API-" + SePay UUID). Because webhook_inbox has a unique constraint on (provider, external_transaction_id),
 * repeated runs and concurrent instances are naturally idempotent (ON CONFLICT DO NOTHING).
 * Downstream payment/ticket processing is then handled by the regular inbox pipeline.
 */
@Service
public class SePayReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(SePayReconciliationService.class);
    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int PER_PAGE = 100;
    private static final int MAX_PAGES_PER_RUN = 20;
    private static final long PAGE_DELAY_MS = 350L; // Respect SePay rate limit of 3 req/s

    // --- Option set WEBHOOK_CONFIG keys for pull-based reconciliation ---
    /** 'true' to enable automatic reconciliation; defaults to 'false' (opt-in after token is set). */
    public static final String KEY_ENABLED = "RECONCILIATION_ENABLED";
    /** SePay API v2 Bearer token. Falls back to env SEPAY_API_TOKEN when blank/null in option set. */
    public static final String KEY_API_TOKEN = "RECONCILIATION_API_TOKEN";
    /** SePay transactions endpoint URL. Falls back to production URL. */
    public static final String KEY_API_URL = "RECONCILIATION_API_URL";
    /** Minimum delay between reconciliation runs in milliseconds. */
    public static final String KEY_INTERVAL_MS = "RECONCILIATION_INTERVAL_MS";
    /** How many hours back each reconciliation run scans. */
    public static final String KEY_LOOKBACK_HOURS = "RECONCILIATION_LOOKBACK_HOURS";

    // Defaults used whenever an option set entry is missing, blank or invalid:
    public static final String DEFAULT_API_URL = "https://userapi.sepay.vn/v2/transactions";
    public static final long DEFAULT_INTERVAL_MS = 300_000L; // 5 minutes (also has a hard floor of 60s in code)
    public static final int DEFAULT_LOOKBACK_HOURS = 24;      // Look back 24 hours each run

    public record ReconciliationSummary(boolean executed, int pagesFetched, int fetchedCount, int enqueuedCount) {}

    private final WebhookConfigReader configReader;
    private final SePayApiClient apiClient;
    private final WebhookInboxQueueService queueService;
    private final ObjectMapper objectMapper;
    private final String envApiToken;

    public SePayReconciliationService(
            WebhookConfigReader configReader,
            SePayApiClient apiClient,
            WebhookInboxQueueService queueService,
            ObjectMapper objectMapper,
            @Value("${SEPAY_API_TOKEN:}") String envApiToken) {
        this.configReader = configReader;
        this.apiClient = apiClient;
        this.queueService = queueService;
        this.objectMapper = objectMapper;
        this.envApiToken = envApiToken;
    }

    public long getIntervalMs() {
        long configured = configReader.getLong(KEY_INTERVAL_MS, DEFAULT_INTERVAL_MS);
        return Math.max(60_000L, configured);
    }

    public ReconciliationSummary reconcileNow() {
        return reconcileAt(LocalDateTime.now(VIETNAM_ZONE));
    }

    ReconciliationSummary reconcileAt(LocalDateTime nowVietnam) {
        // 1. Explicit opt-in flag; disabled by default to avoid API calls before token is configured.
        boolean enabled = Boolean.parseBoolean(configReader.getString(KEY_ENABLED, "false"));
        if (!enabled) {
            return new ReconciliationSummary(false, 0, 0, 0);
        }

        String token = configReader.getString(KEY_API_TOKEN, envApiToken);
        if (token == null || token.isBlank()) {
            log.warn("SePay reconciliation is enabled but no API token is configured (option set {} or env SEPAY_API_TOKEN)",
                    KEY_API_TOKEN);
            return new ReconciliationSummary(false, 0, 0, 0);
        }

        String apiUrl = configReader.getString(KEY_API_URL, DEFAULT_API_URL);
        long lookbackHours = configReader.getLong(KEY_LOOKBACK_HOURS, DEFAULT_LOOKBACK_HOURS);
        if (lookbackHours <= 0 || lookbackHours > 24 * 7) {
            lookbackHours = DEFAULT_LOOKBACK_HOURS;
        }

        // 2. Compute [from, to] window in Vietnam local time, which is what SePay API expects.
        String dateTo = nowVietnam.format(DATE_FORMAT);
        String dateFrom = nowVietnam.minusHours(lookbackHours).format(DATE_FORMAT);

        int pages = 0;
        int fetched = 0;
        int enqueued = 0;

        // 3. Walk pages (newest sorted asc by date) and insert missing items into the inbox atomically.
        for (int page = 1; page <= MAX_PAGES_PER_RUN; page++) {
            SePayApiClient.PageResult result = apiClient.fetchTransactions(
                    apiUrl, token, dateFrom, dateTo, page, PER_PAGE);
            pages++;
            for (SePayApiClient.SePayApiTransaction item : result.items()) {
                fetched++;
                String externalId = buildExternalId(item);
                if (externalId == null) {
                    log.warn("Skipping SePay API transaction without id or reference_number");
                    continue;
                }
                String payload = buildWebhookPayload(externalId, item);
                if (queueService.enqueueIgnore(externalId, payload)) {
                    enqueued++;
                }
            }

            if (!result.hasMore()) {
                break;
            }
            pauseBetweenPages();
        }

        if (enqueued > 0) {
            log.info("SePay reconciliation completed: {} page(s), {} fetched, {} new transaction(s) enqueued",
                    pages, fetched, enqueued);
        }
        return new ReconciliationSummary(true, pages, fetched, enqueued);
    }

    /**
     * Deterministic id namespace ("API-...") so the same API transaction always maps to the same
     * inbox key and never collides with numeric ids coming directly from SePay webhooks.
     */
    private String buildExternalId(SePayApiClient.SePayApiTransaction item) {
        if (item.id() != null && !item.id().isBlank()) {
            return "API-" + item.id();
        }
        if (item.referenceNumber() != null && !item.referenceNumber().isBlank()) {
            return "API-REF-" + item.referenceNumber();
        }
        return null;
    }

    private String buildWebhookPayload(String externalId, SePayApiClient.SePayApiTransaction item) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("id", externalId);
        node.put("transferType", item.transferType() == null ? "in" : item.transferType());
        node.put("transferAmount", item.amountIn());
        if (item.code() != null) {
            node.put("code", item.code());
        } else {
            node.putNull("code");
        }
        if (item.referenceNumber() != null) {
            node.put("referenceCode", item.referenceNumber());
        }
        if (item.content() != null) {
            node.put("content", item.content());
        }
        return node.toString();
    }

    void pauseBetweenPages() {
        try {
            Thread.sleep(PAGE_DELAY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
