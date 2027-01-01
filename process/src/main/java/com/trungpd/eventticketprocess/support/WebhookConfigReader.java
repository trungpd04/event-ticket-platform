package com.trungpd.eventticketprocess.support;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reads runtime worker settings from the {@code WEBHOOK_CONFIG} option set in PostgreSQL.
 * <p>
 * Configuration is read directly from the DB on each worker cycle so changes made via the admin
 * option-set API or SQL take effect without restarting the process. All readers fall back to
 * hard-coded defaults if the row is missing, NULL, blank or (for numbers) non-numeric.
 */
@Component
public class WebhookConfigReader {

    /** Option set code grouping all webhook queue and reconciliation settings. */
    public static final String OPTION_SET_CODE = "WEBHOOK_CONFIG";

    // --- Inbox queue worker keys ---
    public static final String KEY_POLL_INTERVAL_MS = "INBOX_POLL_INTERVAL_MS";
    public static final String KEY_MAX_RETRIES = "INBOX_MAX_RETRIES";
    public static final String KEY_BATCH_SIZE = "INBOX_BATCH_SIZE";

    // Defaults when the option set / values are absent or invalid:
    public static final long DEFAULT_POLL_INTERVAL_MS = 5_000L;  // 5 seconds between inbox polls
    public static final int DEFAULT_MAX_RETRIES = 20;             // Stop retrying after 20 failed attempts
    public static final int DEFAULT_BATCH_SIZE = 20;              // Max inbox rows processed per cycle

    private final EntityManager entityManager;

    public WebhookConfigReader(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Returns trimmed non-blank string value from option set, or {@code defaultValue} if absent. */
    @Transactional(readOnly = true)
    public String getString(String valueCode, String defaultValue) {
        String raw = readRawValue(valueCode);
        return raw == null ? defaultValue : raw;
    }

    /** Parses value as long, returning {@code defaultValue} on missing/blank/non-numeric values. */
    @Transactional(readOnly = true)
    public long getLong(String valueCode, long defaultValue) {
        return parseLong(readRawValue(valueCode), defaultValue);
    }

    /** Parses value as int (with overflow guard), returning {@code defaultValue} if invalid. */
    @Transactional(readOnly = true)
    public int getInt(String valueCode, int defaultValue) {
        long parsed = parseLong(readRawValue(valueCode), defaultValue);
        return parsed > Integer.MAX_VALUE ? defaultValue : (int) parsed;
    }

    /** Reads the raw {@code value} column of an option set value row scoped to WEBHOOK_CONFIG. */
    private String readRawValue(String valueCode) {
        List<?> result = entityManager.createNativeQuery("""
                        SELECT v.value
                        FROM option_set_values v
                        JOIN option_sets s ON s.id = v.option_set_id
                        WHERE s.code = :optionSetCode AND v.code = :valueCode
                        """)
                .setParameter("optionSetCode", OPTION_SET_CODE)
                .setParameter("valueCode", valueCode)
                .setMaxResults(1)
                .getResultList();
        if (result.isEmpty() || result.get(0) == null) {
            return null;
        }
        String value = result.get(0).toString().trim();
        return value.isEmpty() ? null : value;
    }

    private long parseLong(String value, long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
